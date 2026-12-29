# Pair the Fire TV
1. Install the APK (see BUILD_APK.md) and open **Apple TV Experience**.
2. Settings → set **Dashboard address** to your Render URL (or bake it in at build time) → **Connect to Dashboard**.
3. The TV shows an 8-character code (valid 10 minutes, single use).
4. Dashboard → **Devices** → enter the code (optionally name the TV) → **Approve**.
5. The TV connects within a few seconds. Its device token is stored in Android Keystore–backed encrypted storage.
Revoke anytime from Devices; the TV will show "Access revoked" at its next request.
