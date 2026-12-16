# Publication readiness

Reviewed on 2026-12-16. Nothing was pushed or published.

| Check | Result |
| --- | --- |
| Secrets in tracked files | None found by a pattern search. `.env` is ignored. |
| E-mail addresses and 9 digit ID numbers in tracked files | None found. |
| Hard-coded credentials | Demo data only: the `admin` demo password is `admin`, and the academic test accounts have passwords equal to their original user names. |
| Git history | **Open:** the commits carry the author's university e-mail address. |
| Credits | **Open:** confirm with the team members that the text of `CREDITS.md` is acceptable. |
| Licence of this repository | **Open:** there is no `LICENSE` file. The code is shared team work, so choosing a licence needs the team's consent. Without one, others may read but not reuse it. |
| Third-party licences, web client | Runtime packages: MIT 116, ISC 12, OFL-1.1 2 (the fonts), Apache-2.0 1, BSD-3-Clause 1, 0BSD 1, MIT/ISC/BSD-3-Clause 1. The one `UNLICENSED` entry is the private client package itself. Development packages were not listed. |
| Third-party licences, Java | **Not done.** |
| Vulnerabilities, web client | `npm audit --omit=dev`: 0 known vulnerabilities in the runtime packages (2026-12-16). |
| Vulnerabilities, Java | **Not done.** |
| Unnecessary files | None found among tracked files; the largest is the npm lock file. |
| Production configuration | `prod` requires database password and JWT secret, hides the API description, offers no demo login. |
| CI workflow | **Not run on GitHub yet.** The same steps passed locally. |

## Before making the repository public

1. Decide about the e-mail address in the history. Changing it rewrites every commit and needs
   your explicit approval; the alternative is to publish as it is.
2. Get the team's consent for the credits and a licence.
3. Audit the Java dependencies (a Maven vulnerability scanner or GitHub Dependabot) and list their licences.
4. Push to a private repository first and check that the workflow passes there.

## Deployment requirements

- A host that runs three containers (or a static host for the client and two services).
- HTTPS. The session cookie is `Secure`.
- A reverse proxy that overwrites `X-Forwarded-For`, so the login limit sees real addresses.
- About 1 GB of memory: the JVM needs most of it.
- For a public demo: profile `demo`, a fixed `JWT_SECRET`, one API instance.

## Low cost deployment recommendation

**One small virtual server running the existing `compose.yaml`**, with Caddy or nginx in front for
HTTPS. It needs no code changes, the demo reset job keeps running because the process never sleeps,
and the cost is one fixed monthly fee (small providers offer 2 GB servers for a few euros).

The alternative, a free static host plus free tiers for the API and the database, costs nothing but
the API usually sleeps when idle (a slow first visit for a Java service), the nightly reset would not
run reliably and the client would need the API on the same site for its cookie. Prices and free tiers
change often; check them before choosing. Nothing was purchased or deployed.
