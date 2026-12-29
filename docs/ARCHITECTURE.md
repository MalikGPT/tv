# Architecture & security
- **One Render web service** runs Express: `/api/*` plus the built React dashboard. PostgreSQL stores everything durable.
- **Two credential types, kept separate.** Owner = httpOnly SameSite=Strict session cookie (random token, only its SHA-256 stored, 7-day expiry). Device = `Authorization: Bearer` token (only SHA-256 stored, revocable). Owner routes ignore bearer tokens; device routes ignore cookies. Tests verify this.
- **Passwords:** Argon2id. **Owner setup:** registration only works while no owner exists. **Rate limits:** login, pairing, approval, chat.
- **OpenRouter key:** AES-256-GCM with a key derived from `ENCRYPTION_KEY`. Stored as `v1.iv.tag.ciphertext`. Never returned by any endpoint, never sent to the TV, never logged.
- **Pairing:** 8-char code from `crypto.randomInt`, only its hash stored, 10-minute expiry, single use. The TV polls with a secret only it knows; the device token is minted once on first successful poll.
- **Chat:** `POST /api/assistant/chat` is device-only. Model, temperature, max tokens and personality come from server settings; the request body can't override them. No public endpoint can use your OpenRouter account.
- **Retention:** the server never stores conversation text. History is optional and lives on the TV (clear it in the Assistant screen). Expired pairing codes are purged.
- **Sync:** TV pulls config at startup, on resume (max once per minute) and on demand. No WebSockets, no background polling.
- **Voice:** OpenRouter generates text; Android TextToSpeech reads it. The TV reports installed voices; if the chosen voice is missing it falls back to the default and says so.
- **Not possible on Fire OS:** replacing the home screen (an experimental HOME alias is included but disabled), intercepting the Alexa button, changing brightness/Bluetooth, sleeping the TV. The app opens the matching system settings or uses an in-app equivalent and says so.

API summary: `/api/auth/{status,register,login,logout,me,password,sessions}`, `/api/openrouter/{key,models,test,settings}`, `/api/devices/{pair,approve,:id,:id/revoke}`, `/api/tv/{config,sync}`, `/api/assistant/chat`, `/api/overview`, `/api/health`.
