<div align="center">

<img src="assets/sergram-logo.png" alt="SerGram Logo" width="128" />

# SerGram

### Your Telegram. Your Rules.

Automated GitHub Actions builder that clones the official **[TelegramMessenger/Telegram-Android](https://github.com/TelegramMessenger/Telegram-Android)** source code (default `master`), rebrands it to **SerGram** (name + launcher icon), injects verified privacy & chat enhancements, and signs your APK using your existing repository secrets.

</div>

## Repository Structure

- **`sergram-upstream/` + `.github/workflows/build-apk.yml`** — The real production build pipeline that patches and compiles `TelegramMessenger/Telegram-Android` directly on GitHub Actions using upstream's own Gradle wrapper and dynamically matched JDK (JDK 17 for AGP 8.x, JDK 21 for AGP 9.x).
- **`app/`** — Lightweight standalone preview shell used only inside environments without NDK/CMake; it is **not** used by GitHub Actions when building the real SerGram APK.

## How It Works

Every push to `main`, version tag (`v*`), weekly scheduled run, or manual run via **Actions → Build SerGram APK → Run workflow**:

1. Clones `https://github.com/TelegramMessenger/Telegram-Android` on **`master`** (or an optional `telegram_ref` branch/tag/SHA).
2. Detects upstream's exact AGP, Gradle wrapper, `compileSdk`, `buildToolsVersion`, and `ndkVersion` and chooses JDK 17 or JDK 21 accordingly.
3. Runs `sergram-upstream/apply_sergram.py` with **strict hook verification**:
   - Renames the app to **SerGram** across localized string resources.
   - Replaces launcher icons using `assets/sergram-logo.png`.
   - Matches `applicationId` to `GOOGLE_SERVICES_JSON` when provided, or strictly enforces `com.sersegmd.sergram` when absent (fails fast if `org.telegram.messenger` remains).
   - Injects `TELEGRAM_API_ID` & `TELEGRAM_API_HASH` into `BuildVars.java` and disables upstream self-update prompts.
   - Generates `SerGramBuildFeatures.java` so **SerGram Settings** only shows toggles whose hook actually matched in the compiled upstream source — never inactive or phantom switches.
   - Publishes a complete Hook Verification Report to the GitHub Actions run summary and fails fast if critical checks (`app_name_branding`, `application_id_rename`, `build_vars_credentials`, `settings_entry`) miss.
   - Adds native overlays (`SerGramConfig.java`, `SerGramSettingsActivity.java`, `SerGramHistoryActivity.java`, `SerGramFiltersActivity.java`):
     - **Opt-in (OFF by default to protect account & API ID):** Ghost Mode (hide read receipts with manual read-once action, hide typing, stay offline, silent send), Anti-Delete with `[Deleted]` badge (separate private/group and channel caches), Edit History (before & after cached text), Forward without sender name, Hide phone number in drawer, Force call relay (IP protection), Allow screenshots (`FLAG_SECURE`), Save & forward protected content, Hide sponsored ads, and Hide Stories.
     - **Harmless UX tools:** Clean URLs (strips `utm_*`, `fbclid`, `igsh`, `si`, etc. on send & open), EXIF photo metadata stripping, Custom message filters, Quick translate (draft & latest incoming message) with built-in language selector (`ar`/`fr`/`en`+), Zalgo text cleaner, Built-in calculator (`=2+2`), Complete Locked Chat protection (blocking overlay, chat-list preview & notification hiding, auto re-lock on background), Searchable/filterable Edit & Deleted History with copy-old-text and auto size cap, Verified action confirmations (call, voice note, sticker), JSON Settings Backup & Restore, and HTTPS Release Update Checker.
4. Compiles with upstream's own `./gradlew` (`arm64-v8a` default or `all`), signs the APK, cleans up temporary secret files via `if: always()`, and uploads `dist/SerGram-release.apk`.

## Important Notice on Telegram Terms

Features that alter read receipts, typing status, self-destructing/deleted messages, protected content flags, or official sponsored messages are **disabled (OFF) by default**. Enabling them is entirely opt-in and may conflict with Telegram's API/user Terms of Service.

## Configured Repository Secrets

Only your 6 existing GitHub Secrets are used (key alias is auto-detected via `keytool`):

| Secret | Purpose |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded release signing keystore |
| `KEYSTORE_PASSWORD` | Password for the keystore |
| `KEY_PASSWORD` | Password for the signing key |
| `GOOGLE_SERVICES_JSON` | Raw or Base64-encoded `google-services.json` |
| `TELEGRAM_API_ID` | Numeric API ID from `my.telegram.org` |
| `TELEGRAM_API_HASH` | API hash from `my.telegram.org` |