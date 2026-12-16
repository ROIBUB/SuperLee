# GitHub publication guide

Nothing has been pushed. Follow the steps in order; each one is your decision.

## Name and description

- Repository name: `superlee-retail-management`
- Description: *Full-stack retail chain management: staff shifts, inventory, purchasing and truck deliveries (React, Spring Boot, PostgreSQL).*
- Topics: `react`, `typescript`, `spring-boot`, `java`, `postgresql`, `docker`, `full-stack`, `inventory-management`, `flyway`, `playwright`

## Before uploading

1. **Scan for secrets**, files and history. This has not been done with a scanning tool yet:
   `gitleaks git . --redact` (install gitleaks, or use its container image).
2. **E-mail address.** Every commit carries your university address, which becomes visible to anyone who
   can read the repository, and the account may stop working after you graduate. Options:
   publish as it is; or, **before the first push**, rewrite the author of all commits to your GitHub
   `noreply` address. Rewriting changes every commit id and moves the `academic-baseline` tag, so keep a
   copy of the folder first. Nothing was rewritten.
   For future commits: `git config user.email "<id>+<user>@users.noreply.github.com"`.
3. Ask your team members about `CREDITS.md` and a licence.
4. `git status` must be clean, and `.env` must not be tracked (`git ls-files | grep .env` shows only `.env.example`).

## Upload as a private repository

With the GitHub CLI:

```sh
git branch -M main
gh repo create superlee-retail-management --private --source . --remote origin
git push -u origin main
git push origin academic-baseline
```

Without it: create an empty private repository on github.com, then
`git remote add origin https://github.com/<user>/superlee-retail-management.git` and push as above.

## After uploading

1. **Actions** tab: the *Build* workflow has three jobs (backend, frontend, end-to-end). It runs on
   pushes to `main` and on pull requests. It has never run on GitHub; fix anything it reports.
2. **Settings, Code security:** enable Dependabot alerts, secret scanning and push protection where available.
   For update pull requests add `.github/dependabot.yml` with the ecosystems `maven`, `npm` (directory `/frontend`),
   `docker` and `github-actions`.
3. Check that the README, its diagrams and the screenshots render.

## Making it public later

Do this only after the steps above and after the team agreed: **Settings, General, Danger zone,
Change visibility**. Anything published may be copied even if you make it private again.
Then add the repository link (and the demo link, once deployed) to your CV and LinkedIn.

## Decisions that wait for you

| Decision | Why it is yours |
| --- | --- |
| E-mail address in the history | Rewriting history cannot be undone once pushed |
| Licence | The code is shared team work |
| Text of the credits, naming team members | Their personal details |
| Public visibility | Cannot be taken back fully |
| Buying a server or domain | Costs money |
