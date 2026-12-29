# OpenRouter setup
1. Create a key at openrouter.ai (Keys). It starts with `sk-or-v1-`.
2. Dashboard → **AI Assistant** → paste the key → **Save**. It is encrypted (AES-256-GCM) before it reaches the database and is never shown again. **Replace** and **Remove** are on the same card.
3. Search the model list (loaded live from `https://openrouter.ai/api/v1/models`, nothing hardcoded), click one, then **Save changes**.
4. Press **Test connection**. Statuses: Connected · Invalid API key · Model unavailable · Network error · OpenRouter error. The key is never included in results.
5. On the TV, the new model/key is used on the next sync (startup, app resume, or Sync now). No new APK needed. Chat requests always use the dashboard's model; the TV can't override it.

Notes: model cards show input modalities and pricing where OpenRouter provides them. The assistant uses text only, so image/audio features are not enabled. Some models are paid and need credits on your OpenRouter account.
