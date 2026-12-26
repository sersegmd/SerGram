<div align="center">

<img src="assets/sergram-logo.png" alt="SerGram Logo" width="128" />

# SerGram

### Your Telegram. Your Rules.

A native **Kotlin + Jetpack Compose** Android companion app for the **SerGram** power-user Telegram fork.

</div>

## Features

- **Control Hub** — SerGram brand hero, live counters for all imported features & patches, quick-access category tiles, DataStore-persisted privacy toggles (Ghost Mode, Anti-Deletion, Screenshots Anywhere, AdBlock, Protected Chats, Metadata Removal, Force Relay Calls, Zalgo Filter), and an interactive **Regex Filter & Text Cleaner** live tester (`FE013`) supporting Clean, Spoiler, and Hide rules.
- **Features Catalog** — Full searchable catalog of all **449** entries parsed from `FEATURES.md` (`229` SerGram `FE*` + `220` inugram `FI*`) with category, origin, and status filters, bookmarking, detail bottom sheets, copyable reference links, and a **675-patch** breakdown across all 14 patch areas.
- **Plugin Engines & Scanner** — Controls for `inugram` (JavaScript) and `exteraGram` (Python 3.11) engines, Telegram Mirror (`@SeerGram`), Safe/Compatibility/Unsafe mode (with confirmation dialog), the complete **24-grant JS API catalog** with account-takeover guards, and **SerGram Scanner v1.1.0** with pinned SHA-256 digests per ABI, device ABI matching, and a 10-second disable confirmation.
- **What's New & Preferences** — Bilingual **English / Ukrainian** changelogs (`2026-11-10` through `2026-12-14`), official links, Dark / AMOLED / Light theme modes, Sapphire / Crimson accent palettes, Floating Pill / Material 3 bottom navigation styles, compact rows toggle, and local preferences reset.

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material Design 3, Plus Jakarta Sans & JetBrains Mono (bundled locally)
- **State & Persistence:** ViewModel, StateFlow, Jetpack DataStore Preferences
- **Build:** Gradle (Kotlin DSL), AGP 9.1.1, Kotlin 2.4.21, compileSdk 36, minSdk 24

## Notes & Limitations

Because the imported repository contained SerGram's patch stack, plugin engine metadata, assets, features catalog, and changelogs (without upstream Telegram-Android Java/C++ sources or MTProto credentials), live Telegram messaging, MTProto calls, remote engine binary downloads, and native Xposed/QuickJS/Chaquopy plugin execution are not embedded in this standalone app. Privacy toggles, regex rules, grant reviews, and engine preferences are persisted locally on device.