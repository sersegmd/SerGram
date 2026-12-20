 <div align="center">

<img src="assets/sergram-logo.png" alt="SerGram Logo" width="160" />

# SerGram

### Your Telegram. Your Rules.

**An independent, power-user Telegram client for Android.**

Built on top of official Telegram and inugram, powered by a modular patch stack and an extensible plugin engine.

<br />

[**Download SerGram**](https://github.com/sersegmd/SerGram/releases) · [**What's New**](https://github.com/sersegmd/SerGram/releases) · [**Updates Channel**](https://t.me/SeerGram)

<br />

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)](https://www.android.com/)
[![Language](https://img.shields.io/badge/Language-Java%20%7C%20Kotlin%20%7C%20Rust-orange?style=flat-square)](https://github.com/sersegmd/SerGram)
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)
[![GitHub Releases](https://img.shields.io/github/v/release/sersegmd/SerGram?style=flat-square&color=blue)](https://github.com/sersegmd/SerGram/releases)

</div>

---

## Overview

SerGram is an independent Telegram client designed for users who want more control over their messaging experience.

It extends the official Telegram for Android client through a structured Git patch stack built on top of [inugram](https://github.com/teidesu/inugram), combining additional privacy controls, interface customization, productivity tools, AI integrations, and an extensible plugin ecosystem.

Rather than modifying the original experience beyond recognition, SerGram introduces its additional capabilities through a dedicated settings section.

**All SerGram features are organized under:**

`Settings → SerGram`

Each feature category has its own dedicated settings pages, keeping the experience organized and accessible.

## Features

SerGram introduces a collection of power-user features designed to expand what Telegram can do.

For the complete feature list, implementation details, and credits, see [FEATURES.md](FEATURES.md).

### Privacy & Protection

- **Ghost Mode** — Hide read receipts, story views, online status, and typing indicators.
- **Deleted Message History** — Preserve deleted messages and browse message edit history.

### Unlocks & Restrictions

- **Protected Content Controls** — Copy, save, and forward content from protected chats.

### Translation & AI

- **Chat Translation** — Translate conversations directly within the application.
- **Voice Transcription** — Convert voice messages into text.
- **AI Provider Integration** — Connect your own AI providers.

### Chat List & Organization

- **Local Chat Folders** — Create additional folders beyond Telegram's standard folder limit.

### Appearance & Customization

- **Custom Themes** — Personalize the application's visual appearance.
- **Custom Tabs** — Configure navigation and tab layouts.
- **Chat Layouts** — Customize the conversation interface.
- **Message Menus** — Adjust message context-menu behavior.

### Plugins & Performance

- **Plugin System** — Extend SerGram through external plugins.
- **Plugin Catalog** — Discover and install available plugins.
- **Developer SDKs** — Build your own extensions using the JavaScript and Python SDKs.

> Explore the complete feature documentation: [FEATURES.md](FEATURES.md)

---

## Updates & Releases

SerGram uses its official Telegram channel for announcements and its GitHub repository for release distribution.

<div align="center">

### Stay up to date

[![Telegram Channel](https://img.shields.io/badge/Telegram-Updates-26A5E4?style=for-the-badge&logo=telegram&logoColor=white)](https://t.me/SeerGram)
[![GitHub Releases](https://img.shields.io/badge/GitHub-Download-181717?style=for-the-badge&logo=github)](https://github.com/sersegmd/SerGram/releases)

</div>

The official update channel publishes:

- New application versions.
- Release notes and changelogs.
- Feature announcements.
- Security fixes.
- Important project announcements.

### In-App Updates

SerGram includes an integrated update mechanism.

Navigate to:

`Settings → SerGram → About → Updates`

The updater:

1. Checks the official Telegram updates channel.
2. Identifies release announcements published using the `#release` tag.
3. Retrieves the APK matching the device architecture.
4. Offers the downloaded update for installation.

Automatic update checks can be enabled or disabled depending on the selected build channel.

---

## Building from Source

SerGram uses a patch-based architecture to maintain a reproducible development workflow.

The repository includes its own plugin engine, runtime packs, and SDK sources. A separate engine checkout is not required.

### Prerequisites

| Component | Requirement |
|---|---|
| Git | Latest available version |
| Rust | Stable toolchain with Cargo |
| Java | JDK 21 |
| Android SDK Platform | 36 |
| Android Build Tools | 36.0.0 |
| Android NDK | 27.2.12479018 |
| CMake | 3.31.6 |
| Rust Android Targets | Defined in `src/native/rust-toolchain.toml` |

**Windows users:** The setup process creates symbolic links. Make sure your Windows account has permission to create them.

### 1. Clone the Repository

```bash
git clone https://github.com/sersegmd/SerGram.git
cd SerGram
```

### 2. Initialize the Development Environment

From the repository root, run:

```bash
cargo sergram setup
```

This command handles the project initialization workflow:

- Materializes the official Telegram source tree at the pinned commit defined in `patches.toml`.
- Applies the patch stack to the `inugram` branch.
- Links the SerGram fork sources.
- Integrates the vendored plugin engine.
- Generates the required resources and bindings.

### 3. Build the APK

Run:

```bash
cargo sergram build-apk
```

This executes the SerGram build workflow and generates the Android APK.

> **Important:** Use the SerGram build commands rather than running a bare `./gradlew` inside `worktree/`. The project relies on its own setup and preparation pipeline.

### Shortcut Scripts

The repository also provides convenience scripts:

**Build APK**

```bash
scripts/build-apk.sh
```

Runs the complete local build flow:

`Setup → Bridge Trust → Prepare Host → Release APK`

**GitHub Upload**

```bash
scripts/upload-github.sh
```

Automates Git initialization, GitHub repository creation under `sersegmd/SerGram`, and pushing the repository.

For additional instructions, CI configuration, workspace details, and release procedures, consult the [Contributor Guide](docs/README.md).

---

## Project Structure

SerGram is organized around a patch-based architecture with a vendored extension engine.

| Directory / File | Purpose |
|---|---|
| `engine/` | Plugin engine, runtime packs, and SDKs |
| `src/` | SerGram-specific sources and integrations |
| `worktree/` | Materialized Telegram development workspace |
| `patches.toml` | Pinned upstream source and patch configuration |
| `FEATURES.md` | Complete feature documentation |
| `docs/` | Contributor and development documentation |
| `scripts/` | Build and release automation |

*The table describes the main project components; individual files and directories may evolve.*

---

## Documentation

| Document | Description |
|---|---|
| [FEATURES.md](FEATURES.md) | Complete feature list, implementation details, and credits |
| [Contributor Guide](docs/README.md) | Setup, workspace architecture, local builds, and release CI |
| [Plugin Development](docs/README.md#plugin-development) | JavaScript and Python SDK documentation |
| [Release Downloads](https://github.com/sersegmd/SerGram/releases) | Published application releases |
| [Updates Channel](https://t.me/SeerGram) | Official announcements and release notifications |

---

## Credits & Acknowledgements

SerGram stands on the work of several open-source projects and their contributors.

Special thanks to:

- **[inugram](https://github.com/teidesu/inugram)** by [@teidesu](https://github.com/teidesu) — The foundation for the Telegram client modifications.
- **[Telegram for Android](https://github.com/TelegramMessenger/Telegram-Android)** — The official Android client and upstream source.
- **entinyGram Engine** — The original project from which the plugin engine, runtime packs, and SDKs originate.

The plugin engine and its associated development resources are vendored inside [`engine/`](engine/).

Additional feature-specific credits are documented in [FEATURES.md](FEATURES.md).

---

## License

SerGram's patchset and fork code are released under the **MIT License**.

However, the SerGram name and visual identity are explicitly excluded from that license, as described in the [LICENSE](LICENSE) file.

The distributed application also incorporates:

- Telegram for Android, licensed under **GPL-2.0-or-later**.
- Other third-party components, each governed by their respective licenses.

Users and contributors should review the applicable licenses before redistributing modified builds.

---

<div align="center">

<img src="assets/sergram-logo.png" alt="SerGram" width="64" />

### Built for users who want more.

**SerGram** — An independent Telegram experience.

[GitHub](https://github.com/sersegmd/SerGram) · [Releases](https://github.com/sersegmd/SerGram/releases) · [Telegram](https://t.me/SeerGram)

<sub>© SerGram. The project is independently developed and is not an official Telegram product.</sub>

</div>