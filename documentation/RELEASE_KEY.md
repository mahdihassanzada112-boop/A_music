# Permanent release key

The release apk and the `.aab` bundle are signed with a permanent key. **The key is never in
this repository** (it is public). The build reads it from GitHub Actions secrets:

| Secret | What |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | the `.jks` keystore file, base64 on one line |
| `RELEASE_STORE_PASSWORD` | the keystore password |
| `RELEASE_KEY_ALIAS` | the key alias (`amusic`) |
| `RELEASE_KEY_PASSWORD` | the key password (same as the store password for a PKCS12 keystore) |

Without the secrets the release build falls back to the debug key (testing only).

Every update of the app must be signed with this same key and keep the same `applicationId`
(`com.amusic.app`) and a higher `versionCode`. **Losing the keystore or its password means no
more updates for the installed app.** Keep copies of the file and the password in two places
outside GitHub. The CI log prints the certificate's SHA-256 so a build can be checked.
