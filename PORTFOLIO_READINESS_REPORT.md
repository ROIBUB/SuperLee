# Portfolio readiness report

2026-12-16. Nothing was pushed, published, deployed or purchased, and no history was rewritten.

## Status by round

| Round | State |
| --- | --- |
| 1. UI and product | Implemented and tested |
| 2. Reliability, security, QA | Implemented and tested |
| 3. Portfolio and publication | README, screenshots and guides written; the deployment files were not run on a server |

## Business findings

| Finding | Verdict | Handling |
| --- | --- | --- |
| A driver marked "not available" was assigned | Demo data: current week assignments had no availability. A manager overriding availability is original behaviour | Data fixed, warning shown, test added |
| A Tel Aviv employee scheduled in Be'er Sheva | Bug in demo data; the planner itself refuses it | Data fixed, test added |
| Tel Aviv notifications for a Be'er Sheva user | Legitimate for chain-wide permissions | Branch and data scope shown |
| Order numbers repeat between branches | API and database were correct; the delivery screen linked by number only | Fixed, test added |
| Demo visitors could break demo accounts | Bug | Fixed, test added |
| `.env` did not activate the profile without Docker | Bug | Fixed, checked by running the jar |
| A TLS proxy in front would break login | Bug | Trusted proxy setting, checked over HTTPS |

## Verification

| Check | Result |
| --- | --- |
| Backend tests | 106 passed |
| Component tests | 26 passed |
| Browser tests (fresh isolated stack) | 14 passed |
| Type check, lint, production build | No errors |
| Screens at 390, 768, 1366, 1920 px, both themes | Screenshots reviewed on a sample; horizontal overflow and unnamed controls checked automatically on the main screens, fixed. Not every image was inspected by eye |
| Contrast of theme colour pairs | 17 pairs per theme, all at least 4.5:1 |
| Upgrade of a populated database (version 5 to 8) | Row counts unchanged |
| Data after removing and recreating containers | Kept |
| HTTPS behind Caddy | Login, refresh, data change, origin and spoofed header checks passed |
| npm and Java dependency audits | No known vulnerabilities |
| Secret scan (gitleaks, local) | History: no findings. Files: only the ignored local `.env` |

Not tested: touch drag on a real device (a touch sensor with a press delay is configured), screen
readers, load and performance, the server deployment files, GitHub Actions on GitHub.

## Azure preparation (later on 2026-12-16)

Client and API as two containers of one Azure Container App, TLS verified connection to PostgreSQL, a demo
restore that also happens after sleeping, a manual deployment workflow and a Bicep file. Found and fixed on
the way: the connection pool settings in `application.yml` were never applied. The layout was rehearsed
locally and all 14 browser tests passed on it; nothing was run on Azure. Details:
[docs/DEPLOYMENT_GUIDE.md](docs/DEPLOYMENT_GUIDE.md).

## Readiness

| Target | Ready |
| --- | --- |
| Private GitHub repository | After a decision about the e-mail address in the history |
| Public GitHub repository | After the private repository is checked; no licence file by decision |
| Live demo | Azure files prepared and tested on a local copy of the layout; needs the portal steps and a first real deployment |

## Documents

`README.md`, `docs/screenshots/` (14), `docs/DEPLOYMENT_GUIDE.md`, `docs/GITHUB_PUBLICATION_GUIDE.md`,
`docs/PUBLICATION_REVIEW.md`. Interview and resume notes are outside the repository.
