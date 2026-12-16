# Deployment guide (live demo)

Nothing has been deployed. This describes how to do it and what it will cost.

## Options considered

| Option | For | Against |
| --- | --- | --- |
| **One small virtual server with Docker Compose** (recommended) | Runs the repository as it is, never sleeps, the nightly reset works, one fixed fee | You maintain the server (updates, firewall) |
| Free tiers (for example Render for the API and database) | No monthly fee | Render's free web services stop after 15 minutes without traffic and take about a minute to start; a free Render database expires after 30 days and has no backups ([Render documentation](https://render.com/docs/free)). The nightly reset does not run while the service sleeps |
| Static host for the client, managed service for API and database | Little maintenance | The session cookie is `SameSite=Strict`: client and API must be on the same site, so this needs extra proxy rules |

## Recommended architecture

```mermaid
flowchart LR
  U[Visitor] -- HTTPS 443 --> C[Caddy<br/>TLS certificate]
  C --> W[nginx<br/>client, proxy]
  W --> A[API]
  A --> P[(PostgreSQL)]
```

Only Caddy is reachable from outside. nginx and the database listen on `127.0.0.1` on the server.

## Size

**Measured** on the development computer, demo data, no load: API about 290 MB, database about 70 MB,
nginx about 12 MB. Images: API 340 MB, web 84 MB, PostgreSQL 440 MB.

**Estimated** (not measured): 2 virtual CPUs and 2 GB of memory are enough for a demo; 4 GB leaves
room to build the images on the server, which is the heaviest step. Disk: 20 GB. No load test was done.

## Cost

- Server: at Hetzner, a 2 vCPU / 4 GB machine was listed at roughly 4 to 7 euros a month in 2026.
  Public sources disagree and prices changed twice that year, so check the provider's own price page.
- Domain: about 10 to 15 euros a year (estimate). Certificate: free (Let's Encrypt through Caddy).

## Settings (`.env` on the server)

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

## Steps

1. Create a server with a current Linux LTS, add your SSH key, disable password login.
2. Firewall: allow 22, 80 and 443 only.
3. Install Docker Engine with the Compose plugin ([official instructions](https://docs.docker.com/engine/install/)).
4. Point a DNS `A` record of the domain to the server.
5. Clone the repository, create `.env` as above.
6. `docker compose -f compose.yaml -f deploy/server/compose.server.yaml up --build --wait -d`

This server file was checked with `docker compose config`. It was not run on a real server; its
local counterpart (`deploy/local-https`) was run and tested over HTTPS.

## Demo reset, health, logs

- Data is restored daily at 04:00 (`DEMO_RESET_CRON`, time zone from `TZ`). Visitors are signed out then.
- Health: `docker compose ps` shows each service; inside, the API answers `/actuator/health`.
  For outside monitoring request `https://<domain>/` and `https://<domain>/api/v1/auth/demo`.
- Logs: `docker compose logs -f api`. Each request has an id in the log lines. The server file limits
  each container to 3 files of 10 MB.

## Checks after deploying

1. The site opens over HTTPS and `http://` redirects to it.
2. **Explore Demo** signs in, a reload keeps the session, **Sign out** ends it.
3. Change a shift and reload.
4. Six wrong passwords for one user name give "Too many failed attempts"; another device can still sign in.
5. Port 5433 and port 3000 are not reachable from outside.
6. The next morning the data was restored (`docker compose logs api | grep restored`).

## Update and rollback

Before an update back up the database:

```sh
docker compose exec -T db pg_dump -U superlee -Fc superlee > backup.dump
git pull
docker compose -f compose.yaml -f deploy/server/compose.server.yaml up --build --wait -d
```

To roll back, `git checkout <previous commit>` and run the same `up` command. Database migrations only
go forward: if the update added one, restore the backup into an empty database. A demo database can
simply be recreated.

## Limits to expect

One API instance (the login limit is kept in memory), no high availability, no automatic backups.
