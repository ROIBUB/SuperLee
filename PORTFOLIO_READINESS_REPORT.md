# Portfolio readiness report

2026-12-16. Nothing was pushed, published, deployed or purchased, and no history was rewritten.

## Status by round

| Round | State |
| --- | --- |
| 1. UI and product | Implemented and tested |
| 2. Reliability, security, QA | Implemented and tested, except the secret scan of files and history |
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
| Backend tests | 105 passed |
| Component tests | 26 passed |
| Browser tests (fresh isolated stack) | 14 passed |
| Type check, lint, production build | No errors |
| Screens at 390, 768, 1366, 1920 px, both themes | Screenshots reviewed on a sample; horizontal overflow and unnamed controls checked automatically on the main screens, fixed. Not every image was inspected by eye |
| Contrast of theme colour pairs | 17 pairs per theme, all at least 4.5:1 |
| Upgrade of a populated database (version 5 to 8) | Row counts unchanged |
| Data after removing and recreating containers | Kept |
| HTTPS behind Caddy | Login, refresh, data change, origin and spoofed header checks passed |
| npm and Java dependency audits | No known vulnerabilities |

Not tested: touch drag on a real device (a touch sensor with a press delay is configured), screen
readers, load and performance, the server deployment files, GitHub Actions on GitHub.

## Not completed

- **Secret scan of the current files and the Git history** with a scanning tool: refused by the
  assistant's tool permissions. Run `gitleaks git . --redact` before uploading.

## Readiness

| Target | Ready |
| --- | --- |
| Private GitHub repository | After the secret scan and a decision about the e-mail address in the history |
| Public GitHub repository | Also needs the team's consent for credits and licence |
| Live demo | Configuration prepared; needs a server, a domain and a first real deployment |

## Documents

`README.md`, `docs/screenshots/` (14), `docs/DEPLOYMENT_GUIDE.md`, `docs/GITHUB_PUBLICATION_GUIDE.md`,
`docs/PUBLICATION_REVIEW.md`. Interview and resume notes are outside the repository.
