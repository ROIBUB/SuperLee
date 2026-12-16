# Deployment guide

The demo is deployed at <https://superlee.purplepebble-79d3636f.belgiumcentral.azurecontainerapps.io>.
The target is **Microsoft Azure** (Azure for Students). A plain virtual server is described at the end.

## Architecture on Azure

```mermaid
flowchart LR
  U[Visitor] -- HTTPS --> I[Container Apps ingress]
  subgraph R[One replica, 0 or 1]
    W[nginx<br/>React client, proxy] -- localhost --> A[Spring Boot API]
  end
  I --> W
  A -- TLS, verify-full --> P[(PostgreSQL flexible server)]
```

| Part | Azure service | Settings |
| --- | --- | --- |
| Client and API | Container Apps, consumption, one app with two containers | web 0.1 vCPU / 0.2 GiB, api 0.4 vCPU / 0.8 GiB, 0 to 1 replicas |
| Database | Database for PostgreSQL flexible server `superlee-roi-db` | PostgreSQL 17, B1ms, 32 GiB, Israel Central |
| Images | GitHub container registry | private packages, pulled with a read only token |

**Why not Static Web Apps for the client.** The session cookie is `SameSite=Strict`, so the client and
the API must share one address. The free plan of Static Web Apps cannot forward `/api` to a container app,
and students report that their allowed regions do not include the regions Static Web Apps offers
([example](https://learn.microsoft.com/en-us/answers/questions/5833429/student-account-denied-access-to-static-web-app-se)).
Serving the client from nginx beside the API keeps the tested setup and needs no code change.

## Measured

Local copy of this layout (TLS to the database, a database user without superuser rights, TLS in front),
demo data, on a development computer. Azure hardware differs, so treat times as indications.

| API size | Ready after a start | API memory under light load |
| --- | --- | --- |
| 0.25 vCPU, 450 MiB | about 100 s | 217 MiB |
| 0.5 vCPU, 1 GiB | 32 to 46 s | 214 to 230 MiB |
| 1 vCPU, 2 GiB | about 30 s | 221 MiB |

nginx used about 12 MiB. At 0.5 vCPU a single request took 45 to 70 ms; 10 parallel clients had a median
of about 190 ms and no errors. The 14 browser tests passed on this layout. This was not a load test.
The chosen 0.8 GiB leaves a wide margin, and the total (0.5 vCPU, 1 GiB) is an allowed combination.

## Cost

**Verified** from the [Azure retail price list](https://prices.azure.com/api/retail/prices) for Israel
Central on 2026-12-16 (US dollars, before tax):

| Item | Price |
| --- | --- |
| PostgreSQL B1ms | 0.022 per hour (about 16 a month if always on) |
| PostgreSQL storage | 0.164 per GB a month (32 GB: about 5.25) |
| Extra backup storage | 0.105 per GB a month |
| Container Apps active use | 0.000034 per vCPU second, 0.000004 per GiB second |
| Container Apps requests | 0.40 per million |
| Container Registry Basic (not used) | 0.1666 a day |

**Documented allowances**, to confirm for your subscription:
[750 hours of B1ms and 32 GB for 12 months](https://azure.microsoft.com/en-us/free/students) (offered to
new customers), and each month
[180,000 vCPU seconds, 360,000 GiB seconds and 2 million requests](https://learn.microsoft.com/en-us/azure/container-apps/billing)
of Container Apps.

**Estimates:**
- With both allowances: **0 a month** for a demo. The container allowance is about 100 active hours at the
  chosen size; each further hour costs about 0.08.
- If the database allowance does not apply, or after 12 months: about **21 to 22 a month**, so the 100 dollar
  credit lasts about four and a half months. Check *Cost analysis* a few days after creating the server.
- Public addresses are visited by bots, and each visit wakes the app for a few minutes. Watch the usage.

Set a budget with an e-mail alert (*Cost Management, Budgets*, for example 5 a month). A budget warns; it does not stop anything.

## Steps in the portal and Cloud Shell

Passwords are typed only into Azure prompts. Never put them in files, commits or chats.

1. **Database server, Networking:** public access, tick *Allow public access from any Azure service within
   Azure to this server*. Container Apps has no fixed outgoing address on this plan. The protection is then
   TLS and a strong password; private networking would cost more.
2. **Database server, Server parameters:** set `azure.extensions` to include `PGCRYPTO` and save.
   Without it the first start fails at a migration.
3. **Cloud Shell** (no storage account needed): upload [create-database.sql](../deploy/azure/create-database.sql), then
   `psql "host=superlee-roi-db.postgres.database.azure.com user=<admin> dbname=postgres sslmode=require" -f create-database.sql`,
   connect again and run `\password superlee_app` (a long random password; keep it in a password manager).
4. **Subscription, Resource providers:** register `Microsoft.App`.
5. **GitHub**, after the first push: *Actions, Deploy to Azure, Run workflow*. It builds and stores both images.
   The deploy job is skipped. Note the full commit id.
6. **GitHub, Developer settings:** a classic token with only `read:packages`, so Azure can pull the images.
7. **Cloud Shell**, with [containerapp.bicep](../deploy/azure/containerapp.bicep) uploaded:
   `az deployment group create -g rg-superlee -f containerapp.bicep -p imageTag=<commit id>`.
   It asks for the database password, a JWT secret (`openssl rand -base64 48`) and the token.
   It prints the address of the site.

### Automatic deployment (optional, later)

1. Create a *user assigned managed identity*; give it *Contributor* on `rg-superlee` only.
2. Add a federated credential: GitHub Actions, repository `ROIBUB/SuperLee`, branch `main`.
3. In the GitHub repository add the variables `AZURE_CLIENT_ID`, `AZURE_TENANT_ID`,
   `AZURE_SUBSCRIPTION_ID` and `AZURE_DEPLOY_ENABLED` = `true`.

[The workflow](../.github/workflows/deploy-azure.yml) then updates both images when you run it. It stays manual.

## Checks after deploying

1. The first visit after a quiet period waits for the API to start; then the page works.
2. **Explore Demo** signs in, a reload keeps the session, **Sign out** ends it.
   If signing in answers 403, the ingress address is outside `TRUSTED_PROXY`: find the peer address in
   the log of the `web` container and set that range.
3. Run the flow: order missing products, plan a delivery, dispatch, arrive, receive.
4. Six wrong passwords for one user name give "Too many failed attempts"; another device can still sign in.
5. Live logs: `az containerapp logs show -g rg-superlee -n superlee --container api --follow`.

## Behaviour when scaled to zero

- The demo data is restored at 04:00 if the app is running, and otherwise at the next start.
  Restoring signs visitors out.
- A fixed `JWT_SECRET` keeps sessions valid across restarts. The login limit starts again from zero.
- Other daily jobs (closing periodic orders, discounts) are skipped while asleep. That is acceptable for a
  demo; for real use set the minimum replicas to 1, which is billed.

## Rollback and backup

- Run the previous version: `az containerapp update -g rg-superlee -n superlee --container-name api --image ghcr.io/roibub/superlee-api:<old commit>`, and the same for `web`.
- Database migrations only go forward. The server keeps automatic backups (point in time restore creates a
  new server, which costs). A demo database can be recreated instead.
- When the demo is not needed, the server can be stopped for up to 7 days to save hours.

## Alternative: one virtual server with Docker Compose

Runs the repository as it is and never sleeps, but has a monthly fee and needs maintenance. The files
in `deploy/server` were checked with `docker compose config` and not run on a server.

### Settings (`.env` on the server)

| Variable | Value |
| --- | --- |
| `DB_NAME`, `DB_USER` | `superlee` |
| `DB_PASSWORD` | `openssl rand -hex 24` |
| `JWT_SECRET` | `openssl rand -base64 48` |
| `SPRING_PROFILES_ACTIVE` | `demo` |
| `SITE_DOMAIN` | your domain, for example `demo.example.com` |
| `SECURE_COOKIES` | `true` |
| `API_DOCS` | `true` to show Swagger to visitors, `false` to hide it |

`TRUSTED_PROXY` is set by `compose.server.yaml`. CORS needs no setting: the client and the API share one
address. Keep `.env` readable by its owner only (`chmod 600 .env`) and never commit it.

### Steps

1. Create a server with a current Linux LTS, add your SSH key, disable password login.
2. Firewall: allow 22, 80 and 443 only.
3. Install Docker Engine with the Compose plugin ([official instructions](https://docs.docker.com/engine/install/)).
4. Point a DNS `A` record of the domain to the server.
5. Clone the repository, create `.env` as above.
6. `docker compose -f compose.yaml -f deploy/server/compose.server.yaml up --build --wait -d`

This server file was checked with `docker compose config`. It was not run on a real server; its
local counterpart (`deploy/local-https`) was run and tested over HTTPS.

### Demo reset, health, logs

- Data is restored daily at 04:00 (`DEMO_RESET_CRON`, time zone from `TZ`). Visitors are signed out then.
- Health: `docker compose ps` shows each service; inside, the API answers `/actuator/health`.
  For outside monitoring request `https://<domain>/` and `https://<domain>/api/v1/auth/demo`.
- Logs: `docker compose logs -f api`. Each request has an id in the log lines. The server file limits
  each container to 3 files of 10 MB.

### Checks after deploying

1. The site opens over HTTPS and `http://` redirects to it.
2. **Explore Demo** signs in, a reload keeps the session, **Sign out** ends it.
3. Change a shift and reload.
4. Six wrong passwords for one user name give "Too many failed attempts"; another device can still sign in.
5. Port 5433 and port 3000 are not reachable from outside.
6. The next morning the data was restored (`docker compose logs api | grep restored`).

### Update and rollback

Before an update back up the database:

```sh
docker compose exec -T db pg_dump -U superlee -Fc superlee > backup.dump
git pull
docker compose -f compose.yaml -f deploy/server/compose.server.yaml up --build --wait -d
```

To roll back, `git checkout <previous commit>` and run the same `up` command. Database migrations only
go forward: if the update added one, restore the backup into an empty database. A demo database can
simply be recreated.

### Limits to expect

One API instance (the login limit is kept in memory), no high availability, no automatic backups.
