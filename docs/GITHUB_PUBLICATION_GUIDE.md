# GitHub publication guide

Nothing has been pushed. Follow the steps in order; each one is your decision.

## Name and description

- Repository name: `SuperLee`
- Description: *Full-stack retail chain management: staff shifts, inventory, purchasing and truck deliveries (React, Spring Boot, PostgreSQL).*
- Topics: `react`, `typescript`, `spring-boot`, `java`, `postgresql`, `docker`, `full-stack`, `inventory-management`, `flyway`, `playwright`

## Before uploading

1. **Secrets.** The history was scanned with gitleaks on 2026-12-16 with no findings. After new commits
   run `gitleaks git . --redact` again.
2. **E-mail address.** Decide whether the commits keep their author address. It can only be changed
   cleanly before the first push, by rewriting all commits.
3. The repository has no licence file, by decision. The credits of the academic team project stay.
4. `git status` must be clean, and `.env` must not be tracked (`git ls-files | grep .env` shows only `.env.example`).

## Upload as a private repository

With the GitHub CLI:

```sh
git branch -M main
gh repo create SuperLee --private --source . --remote origin
git push -u origin main
git push origin academic-baseline
```

Without it: create an empty private repository on github.com, then
`git remote add origin https://github.com/<user>/SuperLee.git` and push as above.

## After uploading

1. **Actions** tab: the *Build* workflow has three jobs (backend, frontend, end-to-end). It runs on
   pushes to `main` and on pull requests. It has never run on GitHub; fix anything it reports.
2. **Settings, Code security:** enable Dependabot alerts, secret scanning and push protection where available.
   For update pull requests add `.github/dependabot.yml` with the ecosystems `maven`, `npm` (directory `/frontend`),
   `docker` and `github-actions`.
3. Check that the README, its diagrams and the screenshots render.

## Making it public later

Do this only after the steps above: **Settings, General, Danger zone,
Change visibility**. Anything published may be copied even if you make it private again.
Then add the repository link (and the demo link, once deployed) to your CV and LinkedIn.

## Decisions that wait for you

| Decision | Why it is yours |
| --- | --- |
| E-mail address in the history | Rewriting history cannot be undone once pushed |
| Public visibility | Cannot be taken back fully |
| Buying a server or domain | Costs money |
