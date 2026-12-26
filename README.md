<div align="center">

<img src="assets/sergram-logo.png" alt="SerGram Logo" width="128" />

# SerGram

### Your Telegram. Your Rules.

A polished Android app built with Kotlin and Jetpack Compose, configured for automated APK builds via GitHub Actions.

</div>

## Automated Builds (GitHub Actions)

The workflow at `.github/workflows/build-apk.yml` automatically builds, signs, and uploads the APK on every push to `main`, on version tags (`v*`), or manually via **Actions → Build SerGram APK → Run workflow**.

### Configured Repository Secrets

| Secret | Purpose |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded release signing keystore |
| `KEYSTORE_PASSWORD` | Password for the keystore |
| `KEY_PASSWORD` | Password for the signing key (alias is auto-detected if `KEY_ALIAS` is not set) |
| `GOOGLE_SERVICES_JSON` | Raw or Base64-encoded `google-services.json` |
| `TELEGRAM_API_ID` | Numeric API ID from `my.telegram.org` |
| `TELEGRAM_API_HASH` | API hash from `my.telegram.org` |

Temporary secret files are deleted automatically after every run via an `if: always()` cleanup step.