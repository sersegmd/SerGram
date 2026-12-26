<div align="center">

<img src="assets/sergram-logo.png" alt="SerGram Logo" width="128" />

# SerGram

### Your Telegram. Your Rules.

Automated GitHub Actions builder that clones the official **[TelegramMessenger/Telegram-Android](https://github.com/TelegramMessenger/Telegram-Android)** source code, rebrands it to **SerGram** (name + launcher icon), injects native privacy & freedom features, and signs your APK using your existing repository secrets.

</div>

## How It Works

Every push to `main`, version tag (`v*`), or manual run via **Actions → Build SerGram APK → Run workflow**:

1. Clones `https://github.com/TelegramMessenger/Telegram-Android` (with submodules; optionally pin a branch/tag via `telegram_ref`).
2. Runs `sergram-upstream/apply_sergram.py` to:
   - Rename the app to **SerGram** across localized string resources.
   - Replace launcher icons using `assets/sergram-logo.png`.
   - Match `applicationId` to your `GOOGLE_SERVICES_JSON` package name (or `com.sersegmd.sergram` when absent).
   - Inject `TELEGRAM_API_ID` & `TELEGRAM_API_HASH` into `BuildVars.java` and disable upstream self-update prompts.
   - Add **SerGram Settings** (`SerGramConfig.java` + `SerGramSettingsActivity.java`) natively inside Telegram: Ghost Mode (hide read receipts, hide typing, stay offline, silent send), Anti-Deletion, Sponsored Ad Blocker, Allow Screenshots (`FLAG_SECURE` bypass), Bypass Copy/Forward restrictions, Zalgo text cleaner, and Built-in Calculator (`=2+2`).
3. Detects the exact `compileSdk`, `buildToolsVersion`, and `ndkVersion` from upstream Gradle files, compiles the APK (default `arm64-v8a` for speed, or `all`), signs it, cleans up all secret temp files via `if: always()`, and uploads `dist/SerGram-release.apk`.

## Configured Repository Secrets

Only your 6 existing GitHub Secrets are required (key alias is auto-detected via `keytool`):

| Secret | Purpose |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded release signing keystore |
| `KEYSTORE_PASSWORD` | Password for the keystore |
| `KEY_PASSWORD` | Password for the signing key |
| `GOOGLE_SERVICES_JSON` | Raw or Base64-encoded `google-services.json` |
| `TELEGRAM_API_ID` | Numeric API ID from `my.telegram.org` |
| `TELEGRAM_API_HASH` | API hash from `my.telegram.org` |