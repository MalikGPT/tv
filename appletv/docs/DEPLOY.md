# Deploy to Render

1. **Put the project on GitHub.** Create an empty private repo, then from the project root: `git init && git add . && git commit -m "Apple TV Experience" && git branch -M main && git remote add origin <your-repo-url> && git push -u origin main`. `.gitignore` already excludes `.env` and build output.
2. **Connect to Render.** Render dashboard → New → Blueprint → pick the repo. Render reads `render.yaml` and proposes one web service (`apple-tv-control-center`) and one database (`appletv-db`). Click Apply.
3. **Wait for the first deploy** (a few minutes: it builds the dashboard, then the backend, then runs migrations on start). `ENCRYPTION_KEY` is generated for you and `DATABASE_URL` is wired automatically. Health check: `/api/health`.
4. **Create the owner account.** Open the service URL (`https://apple-tv-control-center-xxxx.onrender.com`). The first visit shows "Create your owner account". Registration closes permanently once one owner exists.
5. **Add your OpenRouter key and model** — see [OPENROUTER.md](OPENROUTER.md).
6. **Pair the TV** — see [PAIRING.md](PAIRING.md).

## Things to know about Render
- **Free web services sleep** after ~15 minutes idle; the first request then takes 30–60 s. The TV app retries and waits up to ~2 minutes, and the dashboard shows a friendly message.
- **Free PostgreSQL expires** (about 30 days when I last checked; verify current terms on Render's pricing page). Use a paid database plan for permanent data, or you'll lose settings and have to re-pair.
- **Never change or lose `ENCRYPTION_KEY`.** If it changes, the stored OpenRouter key can't be decrypted and you simply enter the key again in the dashboard. Nothing else is affected.
- The backend serves the dashboard itself, so there is one URL and no CORS setup. Custom domain: add it in Render and use it as the TV's dashboard address.
