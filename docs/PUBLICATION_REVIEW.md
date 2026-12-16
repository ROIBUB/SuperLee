# Publication readiness

Reviewed on 2026-12-16. Nothing was pushed or published.

| Check | Result |
| --- | --- |
| Secrets in current files | An earlier pattern search of tracked files found none. `.env` is ignored. |
| Secrets in the Git history | **Open: not scanned.** A local scan with gitleaks was refused by the tool permissions of the assistant. |
| E-mail addresses and 9 digit ID numbers in tracked files | An earlier search found none. |
| Hard-coded credentials | Demo data only: the `admin` demo password is `admin`, and the academic test accounts have passwords equal to their original user names. |
| Git history authors | **Open:** all commits carry the author's university e-mail address. |
| Credits | **Open:** confirm with the team members that the text of `CREDITS.md` is acceptable. |
| Licence of this repository | **Open:** there is no `LICENSE` file. The code is shared team work, so choosing a licence needs the team's consent. Without one, others may read but not reuse it. |
| Third-party licences, client runtime | MIT 116, ISC 12, OFL-1.1 2 (the fonts), Apache-2.0 1, BSD-3-Clause 1, 0BSD 1, MIT/ISC/BSD-3-Clause 1 (the private client package is the only unlicensed entry) |
| Third-party licences, client development | MIT 218, Apache-2.0 21, MPL-2.0 12 (build tools), ISC 11, BSD 10, other permissive 9 |
| Third-party licences, Java runtime | Mostly Apache-2.0; also MIT, BSD-2-Clause (PostgreSQL driver), EPL/LGPL (Logback), EPL/GPL with classpath exception (Jakarta annotations), EDL, CC0. All are used as unmodified libraries |
| Vulnerabilities, npm | `npm audit`, runtime and development packages: 0 known (2026-12-16) |
| Vulnerabilities, Java | 143 resolved dependencies checked against the OSV database: 0 known (2026-12-16) |
| Unnecessary files | None found among tracked files |
| Production configuration | `prod` requires a database password and a JWT secret, hides the API description, offers no demo login |
| CI workflow | **Not run on GitHub yet.** The workflow file parses and its steps passed locally |

## Before making the repository public

1. Scan the history for secrets, for example `gitleaks git . --redact`.
2. Decide about the e-mail address in the history. Changing it rewrites every commit and needs
   your explicit approval; the alternative is to publish as it is.
3. Get the team's consent for the credits and a licence.
4. Push to a private repository first and check that the workflow passes there.

Deployment requirements and costs: [DEPLOYMENT_GUIDE.md](DEPLOYMENT_GUIDE.md).
