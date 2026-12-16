// The application on Azure Container Apps: nginx (public) and the API in one replica, talking over localhost.
// The database is an existing Azure Database for PostgreSQL flexible server; this file does not create or change it.
// Creating it (the three secrets are asked for and not echoed):
//   az deployment group create -g rg-superlee -f deploy/azure/containerapp.bicep -p imageTag=<commit>

param location string = 'israelcentral'
param appName string = 'superlee'
@description('Server name of the PostgreSQL flexible server')
param dbServer string = 'superlee-roi-db'
param dbName string = 'superlee'
param dbUser string = 'superlee_app'
@description('Owner of the GitHub container registry packages, in lower case')
param imageOwner string = 'roibub'
param imageTag string
param registryUser string = 'ROIBUB'

@secure()
param dbPassword string
@secure()
@minLength(32)
param jwtSecret string
@description('A GitHub token that may only read packages (read:packages)')
@secure()
param registryToken string

resource environment 'Microsoft.App/managedEnvironments@2024-03-01' = {
  name: '${appName}-env'
  location: location
  properties: {
    // No log workspace: logs can be watched live and nothing is stored or billed
    workloadProfiles: [ { name: 'Consumption', workloadProfileType: 'Consumption' } ]
  }
}

resource app 'Microsoft.App/containerApps@2024-03-01' = {
  name: appName
  location: location
  properties: {
    environmentId: environment.id
    workloadProfileName: 'Consumption'
    configuration: {
      activeRevisionsMode: 'Single'
      ingress: { external: true, targetPort: 8080, allowInsecure: false }
      registries: [ { server: 'ghcr.io', username: registryUser, passwordSecretRef: 'registry-token' } ]
      secrets: [
        { name: 'db-password', value: dbPassword }
        { name: 'jwt-secret', value: jwtSecret }
        { name: 'registry-token', value: registryToken }
      ]
    }
    template: {
      // Scales to zero without visitors. Never more than one: the login limit is kept in memory
      scale: { minReplicas: 0, maxReplicas: 1 }
      containers: [
        {
          name: 'web'
          image: 'ghcr.io/${imageOwner}/superlee-web:${imageTag}'
          resources: { cpu: json('0.1'), memory: '0.2Gi' }
          env: [
            { name: 'API_UPSTREAM', value: '127.0.0.1:8081' }
            // The ingress of Container Apps connects from this shared address range
            { name: 'TRUSTED_PROXY', value: '100.64.0.0/10' }
          ]
        }
        {
          name: 'api'
          image: 'ghcr.io/${imageOwner}/superlee-api:${imageTag}'
          resources: { cpu: json('0.4'), memory: '0.8Gi' }
          env: [
            { name: 'DB_HOST', value: '${dbServer}.postgres.database.azure.com' }
            { name: 'DB_PORT', value: '5432' }
            { name: 'DB_NAME', value: dbName }
            { name: 'DB_USER', value: dbUser }
            { name: 'DB_PASSWORD', secretRef: 'db-password' }
            // Encrypted, and the server must prove its name with a certificate of a public authority
            { name: 'DB_URL_PARAMS', value: '?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory' }
            { name: 'DB_POOL_SIZE', value: '5' }
            { name: 'SPRING_PROFILES_ACTIVE', value: 'demo' }
            { name: 'JWT_SECRET', secretRef: 'jwt-secret' }
            { name: 'SECURE_COOKIES', value: 'true' }
            { name: 'FORWARD_HEADERS', value: 'framework' }
            { name: 'TZ', value: 'Asia/Jerusalem' }
          ]
          probes: [
            // Starting takes about 45 seconds with this size; allow up to three minutes
            { type: 'Startup', httpGet: { path: '/actuator/health/liveness', port: 8081 }, initialDelaySeconds: 20, periodSeconds: 16, failureThreshold: 10 }
            { type: 'Liveness', httpGet: { path: '/actuator/health/liveness', port: 8081 }, periodSeconds: 30 }
            { type: 'Readiness', httpGet: { path: '/actuator/health/readiness', port: 8081 }, periodSeconds: 10 }
          ]
        }
      ]
    }
  }
}

output url string = 'https://${app.properties.configuration.ingress.fqdn}'
