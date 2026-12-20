<p align="center">
  <img src="assets/banner.svg" width="100%" alt="SerGram" />
</p>

# SerGram

an independent power-user Telegram client for Android, built as a git patch stack on top of official Telegram and inugram.

[download](https://github.com/sersegmd/SerGram/releases) · [updates channel](https://t.me/SeerGram)

## highlights

everything SerGram adds lives in **settings → SerGram**, grouped into pages. the full list is in [FEATURES.md](FEATURES.md).

- [ghost mode](FEATURES.md#privacy--protection): hide read receipts, story views, online status and typing.
- [kept deleted messages](FEATURES.md#privacy--protection): keep deleted messages and browse the edit history.
- [protected content](FEATURES.md#unlocks--restrictions): copy, save and forward from protected chats.
- [translation & ai](FEATURES.md#translation--ai): translate chats, transcribe voice, use your own ai providers.
- [local chat folders](FEATURES.md#chat-list--folders): create more folders after reaching telegram's limit.
- [custom interface](FEATURES.md#appearance--customization): themes, tabs, chat layout and message menus.
- [plugin system](FEATURES.md#proxy-plugins--performance): plugins from the catalog or your own with the sdk.

## updates

new versions, release notes, feature announcements and security fixes are published in the official telegram channel [@SeerGram](https://t.me/SeerGram). release artifacts are published on the [github releases](https://github.com/sersegmd/SerGram/releases) page. the in-app updater (settings → SerGram → about → updates) resolves the same channel: it checks `#release` posts, downloads the posted APK matching your architecture and offers installation. automatic update checks can be enabled or disabled per build channel.

## building

1. install git and rust with cargo. setup creates symbolic links; on windows, make sure the current user can create them.
2. clone this repository — the plugin engine sources are vendored inside it under [`engine/`](engine/), no separate checkout is needed:

```sh
git clone https://github.com/sersegmd/SerGram.git SerGram
cd SerGram
```

3. run `cargo sergram setup` from the repository root. this materializes the stock Telegram tree at the pinned commit from [patches.toml](patches.toml), replays the patch stack onto branch `inugram`, links fork sources and generates resources and bindings.
4. toolchain: JDK 21, Android SDK platform 36, build-tools 36.0.0, NDK 27.2.12479018, CMake 3.31.6, and the Rust Android targets from `src/native/rust-toolchain.toml`. local preview builds run through `cargo sergram build-apk` (never a bare `./gradlew` in `worktree/`). full details, CI and release flow: [docs/README.md](docs/README.md).

shortcut scripts (wrap the same commands):

```sh
scripts/build-apk.sh        # full local flow: setup → bridge trust → prepare-host → release APK
scripts/upload-github.sh    # initialize git, create sersegmd/SerGram on GitHub and push
```

## docs

- [contributor guide](docs/README.md): setup, workspace layout, local builds and release CI.
- [features and patches](FEATURES.md): what ships and where it lives.
- [JavaScript and Python SDKs](docs/README.md#plugin-development): guides for plugin authors.

## credits

SerGram builds on [inugram](https://github.com/teidesu/inugram) by [@teidesu](https://github.com/teidesu) and the official [telegram for android](https://github.com/TelegramMessenger/Telegram-Android) client. the plugin engine, runtime packs and SDKs live under [engine/](engine/) and originate from the original entinyGram engine project. thanks to the forks credited next to each feature in [FEATURES.md](FEATURES.md).

## license

the patchset and fork code are released under the [MIT license](LICENSE). the SerGram name and visual identity are excluded from that license, as described in [LICENSE](LICENSE). the built app contains telegram for android (GPL-2.0-or-later) and other third-party components under their own licenses.
