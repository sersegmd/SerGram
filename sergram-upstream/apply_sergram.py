#!/usr/bin/env python3
import json
import os
import re
import shutil
import sys
from dataclasses import dataclass
from pathlib import Path

APP_NAME = "SerGram"
APP_NAME_BETA = "SerGram Beta"
DEFAULT_APP_ID = "com.sersegmd.sergram"
ORIG_APP_ID = "org.telegram.messenger"

OVERLAY_JAVA_FILES = (
    "SerGramConfig.java",
    "SerGramFeatureVisibility.java",
    "SerGramLiveTyping.java",
    "SerGramCustomEmoji.java",
    "SerGramCustomEmojiActivity.java",
    "SerGramProfileCustomization.java",
    "SerGramProfileEditorActivity.java",
    "SerGramHistoryActivity.java",
    "SerGramFiltersActivity.java",
    "SerGramSettingsActivity.java",
)


def log(tag: str, msg: str) -> None:
    print(f"[{tag}] {msg}", flush=True)


@dataclass
class HookResult:
    name: str
    status: str  # PATCHED | SKIPPED | MISSED
    detail: str
    critical: bool = False

    @property
    def is_active(self) -> bool:
        return self.status in ("PATCHED", "SKIPPED")


class HookTracker:
    def __init__(self) -> None:
        self.results: dict[str, HookResult] = {}

    def record(self, name: str, status: str, detail: str = "", critical: bool = False) -> None:
        self.results[name] = HookResult(name=name, status=status, detail=detail, critical=critical)
        tag = {"PATCHED": "OK", "SKIPPED": "SKIP", "MISSED": "MISS"}.get(status, status)
        suffix = f" ({detail})" if detail else ""
        if status == "MISSED" and critical:
            log("ERROR", f"[CRITICAL] {name}{suffix}")
        else:
            log(tag, f"{name}{suffix}")

    def is_active(self, name: str) -> bool:
        r = self.results.get(name)
        return bool(r and r.is_active)

    def critical_failures(self) -> list[HookResult]:
        return [r for r in self.results.values() if r.critical and not r.is_active]

    def summary_counts(self, feature_names: list[str]) -> tuple[int, int]:
        patched = sum(1 for k in feature_names if self.is_active(k))
        return patched, len(feature_names)

    def print_report(self) -> None:
        log("REPORT", "=== SerGram Hook Verification Report ===")
        for r in self.results.values():
            crit = " [CRITICAL]" if r.critical else ""
            det = f" — {r.detail}" if r.detail else ""
            print(f"  {r.status:<7} {r.name}{crit}{det}", flush=True)
        total = len(self.results)
        active = sum(1 for r in self.results.values() if r.is_active)
        missed = sum(1 for r in self.results.values() if r.status == "MISSED")
        log("REPORT", f"Total: {active}/{total} active, {missed} missed")

    def write_json(self, path: Path, extra: dict | None = None) -> None:
        payload = {
            "hooks": {
                k: {
                    "status": v.status,
                    "active": v.is_active,
                    "critical": v.critical,
                    "detail": v.detail,
                }
                for k, v in self.results.items()
            },
        }
        if extra:
            payload.update(extra)
        path.write_text(json.dumps(payload, indent=2), encoding="utf-8")


def check_brace_balance(text: str) -> bool:
    depth = 0
    in_str = False
    in_char = False
    in_line_comment = False
    in_block_comment = False
    i = 0
    n = len(text)
    while i < n:
        c = text[i]
        nxt = text[i + 1] if i + 1 < n else ""
        if in_line_comment:
            if c == "\n":
                in_line_comment = False
        elif in_block_comment:
            if c == "*" and nxt == "/":
                in_block_comment = False
                i += 1
        elif in_str:
            if c == "\\":
                i += 1
            elif c == '"':
                in_str = False
        elif in_char:
            if c == "\\":
                i += 1
            elif c == "'":
                in_char = False
        else:
            if c == "/" and nxt == "/":
                in_line_comment = True
                i += 1
            elif c == "/" and nxt == "*":
                in_block_comment = True
                i += 1
            elif c == '"':
                in_str = True
            elif c == "'":
                in_char = True
            elif c == "{":
                depth += 1
            elif c == "}":
                depth -= 1
                if depth < 0:
                    return False
        i += 1
    return depth == 0


def safe_write_java(path: Path, old_text: str, new_text: str, label: str) -> bool:
    if new_text == old_text:
        return False
    if not check_brace_balance(new_text):
        log("ERROR", f"{label}: brace balance check failed, reverting {path.name}")
        return False
    path.write_text(new_text, encoding="utf-8")
    log("OK", f"Wrote {path.name} ({label})")
    return True


def resolve_target_package(tg_root: Path) -> tuple[str, bool]:
    for gs in (
        tg_root / "TMessagesProj_App" / "google-services.json",
        tg_root / "TMessagesProj" / "google-services.json",
    ):
        if gs.is_file() and gs.stat().st_size > 0:
            try:
                data = json.loads(gs.read_text(encoding="utf-8"))
                for c in data.get("client", []):
                    pkg = (
                        c.get("client_info", {})
                        .get("android_client_info", {})
                        .get("package_name", "")
                        .strip()
                    )
                    if pkg:
                        log("OK", f"Matched applicationId to google-services.json: {pkg}")
                        return pkg, True
            except Exception as exc:
                log("WARN", f"Could not parse {gs}: {exc}")
    log("INFO", f"No google-services.json found; enforcing default applicationId: {DEFAULT_APP_ID}")
    return DEFAULT_APP_ID, False


def _replace_telegram_text_node(text: str) -> str:
    """Replace standalone Telegram/TELEGRAM/Arabic/Russian brand mentions with 'SerGram' while preserving URLs, handles, domains, and package names."""
    if not any(k in text for k in ("Telegram", "TELEGRAM", "telegram", "تيليجرام", "تليجرام", "تليغرام", "تلغرام", "Телеграм", "ТЕЛЕГРАМ")):
        return text
    masks: list[str] = []

    def _mask(m: re.Match[str]) -> str:
        idx = len(masks)
        masks.append(m.group(0))
        return f"\x00SG{idx}\x00"

    masked = re.sub(
        r"https?://[^\s<\"')]+|t\.me/[^\s<\"')]+|[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+|@[A-Za-z0-9_]+|\b[A-Za-z0-9_-]*telegram[A-Za-z0-9_-]*(?:\.[A-Za-z0-9_-]+)+|\b[A-Za-z0-9_-]+(?:\.[A-Za-z0-9_-]+)*\.telegram(?:\.[A-Za-z0-9_-]+)+",
        _mask,
        text,
        flags=re.IGNORECASE,
    )
    masked = re.sub(r"(?:(?<=\\n)|(?<![A-Za-z0-9]))[Tt][Ee][Ll][Ee][Gg][Rr][Aa][Mm](?![A-Za-z0-9])", APP_NAME, masked)
    masked = re.sub(r"تيليجرام|تليجرام|تليغرام|تلغرام|Телеграм|ТЕЛЕГРАМ", APP_NAME, masked)
    for idx, orig_val in enumerate(masks):
        masked = masked.replace(f"\x00SG{idx}\x00", orig_val)
    return masked


def patch_strings(tg_root: Path, tracker: HookTracker) -> None:
    res_dirs = [p for p in tg_root.glob("TMessagesProj*/src/main/res") if p.is_dir()]
    if not res_dirs:
        tracker.record("app_name_branding", "MISSED", "res dir not found", critical=True)
        return
    replacements = {
        "AppName": APP_NAME,
        "AppNameBeta": APP_NAME_BETA,
        "Page1Title": APP_NAME,
        "AppUpdate": f"Update {APP_NAME}",
        "AppUpdateBeta": f"Update {APP_NAME_BETA}",
        "MapPreviewProviderTelegram": APP_NAME,
        "WalletTransactionTelegram": APP_NAME,
        "OpenInTelegramBrowser": f"Open in {APP_NAME}",
        "TelegramVersion": f"{APP_NAME} for Android %1$s",
    }
    changed = 0
    already_branded = 0
    total_word_repls = 0
    tag_text_re = re.compile(r"(<(?:string|item)\b[^>]*>)(.*?)(</(?:string|item)>)", flags=re.DOTALL)
    for res_dir in res_dirs:
        for xml in res_dir.glob("values*/strings.xml"):
            txt = xml.read_text(encoding="utf-8", errors="replace")
            orig = txt
            if f'<string name="AppName">{APP_NAME}</string>' in txt:
                already_branded += 1
            for key, val in replacements.items():
                txt = re.sub(
                    rf'(<string\s+name="{key}"[^>]*>).*?(</string>)',
                    rf"\g<1>{val}\g<2>",
                    txt,
                    flags=re.DOTALL,
                )

            def _rewrite_entry(m: re.Match[str]) -> str:
                nonlocal total_word_repls
                body = m.group(2)
                new_body = _replace_telegram_text_node(body)
                if new_body != body:
                    total_word_repls += 1
                return m.group(1) + new_body + m.group(3)

            txt = tag_text_re.sub(_rewrite_entry, txt)
            if txt != orig:
                xml.write_text(txt, encoding="utf-8")
                changed += 1
    if changed > 0:
        tracker.record("app_name_branding", "PATCHED", f"{changed} locale files across {len(res_dirs)} modules ({total_word_repls} string entries rebranded)", critical=True)
    elif already_branded > 0:
        tracker.record("app_name_branding", "SKIPPED", f"already branded in {already_branded} files", critical=True)
    else:
        tracker.record("app_name_branding", "MISSED", "no strings.xml matched AppName", critical=True)


def patch_locale_controller(tg_root: Path, tracker: HookTracker) -> None:
    """Scrub Telegram/تيليجرام brand text in cloud-downloaded language packs at runtime."""
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/LocaleController.java"
    if not path.is_file():
        tracker.record("runtime_rebrand", "MISSED", "LocaleController.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig
    if "SERGRAM_RUNTIME_REBRAND" in txt:
        tracker.record("runtime_rebrand", "SKIPPED", "already patched")
        return
    txt, n1 = re.subn(
        r"(private\s+String\s+getStringInternal\s*\(\s*String\s+key\s*,\s*String\s+fallback\s*,\s*int\s+res\s*\)\s*\{\s*\n\s*final\s+String\s+value\s*=\s*getStringV2\(key,\s*res,\s*fallback\);\s*\n\s*if\s*\(\s*value\s*==\s*null\s*\)\s*\{\s*\n\s*return\s*\"LOC_ERR:\"\s*\+\s*key;\s*\n\s*\}\s*\n\s*)return\s+value;",
        r"\g<1>return com.sergram.SerGramConfig.rebrandText(value); /* SERGRAM_RUNTIME_REBRAND */",
        txt,
        count=1,
    )
    txt, n2 = re.subn(
        r"(public\s+static\s+String\s+getServerString\s*\(\s*String\s+key\s*\)\s*\{.*?)(return\s+value;)",
        r"\g<1>return com.sergram.SerGramConfig.rebrandText(value); /* SERGRAM_RUNTIME_REBRAND_SRV */",
        txt,
        count=1,
        flags=re.DOTALL,
    )
    if (n1 > 0 or n2 > 0) and safe_write_java(path, orig, txt, "LocaleController runtime SerGram rebrand"):
        tracker.record("runtime_rebrand", "PATCHED", f"internal={n1}, server={n2}")
    else:
        tracker.record("runtime_rebrand", "MISSED", f"internal={n1}, server={n2}")


def patch_package_identity(tg_root: Path, target_pkg: str, has_gs: bool, tracker: HookTracker) -> None:
    if target_pkg == ORIG_APP_ID:
        if not has_gs:
            tracker.record("application_id_rename", "MISSED", f"refusing {ORIG_APP_ID} without google-services.json", critical=True)
        else:
            tracker.record("application_id_rename", "SKIPPED", f"matched google-services.json ({ORIG_APP_ID})")
        return

    for rel in (
        "TMessagesProj/src/main/res/xml/auth.xml",
        "TMessagesProj/src/main/res/xml/sync_contacts.xml",
    ):
        p = tg_root / rel
        if p.is_file():
            txt = p.read_text(encoding="utf-8")
            new_txt = txt.replace(
                f'android:accountType="{ORIG_APP_ID}"',
                f'android:accountType="{target_pkg}"',
            )
            if new_txt != txt:
                p.write_text(new_txt, encoding="utf-8")
                log("OK", f"Updated accountType in {rel} -> {target_pkg}")

    contacts = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/ContactsController.java"
    if contacts.is_file():
        txt = contacts.read_text(encoding="utf-8")
        new_txt = txt.replace(f'"{ORIG_APP_ID}"', f'"{target_pkg}"')
        if new_txt != txt:
            safe_write_java(contacts, txt, new_txt, "ContactsController accountType")

    app_gradle = tg_root / "TMessagesProj_App/build.gradle"
    if not app_gradle.is_file():
        tracker.record("application_id_rename", "MISSED", "TMessagesProj_App/build.gradle not found", critical=True)
        return

    txt = app_gradle.read_text(encoding="utf-8")
    new_txt = txt
    # Handle applicationId = "...", defaultConfig.applicationId = "...", and Groovy applicationId "..."
    new_txt = re.sub(
        r"""(\bapplicationId\s*=\s*)['"]org\.telegram\.messenger(?:\.[^'"]*)?['"]""",
        rf'\g<1>"{target_pkg}"',
        new_txt,
    )
    new_txt = re.sub(
        r"""(\bdefaultConfig\.applicationId\s*=\s*)APP_PACKAGE\b""",
        rf'\g<1>"{target_pkg}"',
        new_txt,
    )
    new_txt = re.sub(
        r"""(\bapplicationId\s+)['"]org\.telegram\.messenger(?:\.[^'"]*)?['"]""",
        rf'\g<1>"{target_pkg}"',
        new_txt,
    )

    leftover = re.search(
        r"""\bapplicationId\s*(?:=|\s)\s*['"]org\.telegram\.messenger(?:\.[^'"]*)?['"]""",
        new_txt,
    )
    if leftover:
        tracker.record(
            "application_id_rename",
            "MISSED",
            f"upstream applicationId remained: {leftover.group(0)}",
            critical=True,
        )
        return

    if new_txt != txt:
        app_gradle.write_text(new_txt, encoding="utf-8")
        tracker.record("application_id_rename", "PATCHED", f"set to {target_pkg}", critical=True)
    elif f'"{target_pkg}"' in txt or f"'{target_pkg}'" in txt:
        tracker.record("application_id_rename", "SKIPPED", f"already {target_pkg}", critical=True)
    else:
        tracker.record("application_id_rename", "MISSED", "no applicationId declaration found", critical=True)


def patch_build_vars(tg_root: Path, tracker: HookTracker) -> None:
    build_vars = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java"
    if not build_vars.is_file():
        tracker.record("build_vars_credentials", "MISSED", "BuildVars.java not found", critical=True)
        return
    api_id = os.environ.get("TELEGRAM_API_ID", "").strip()
    api_hash = os.environ.get("TELEGRAM_API_HASH", "").strip()
    need_creds = bool(api_id or api_hash)

    txt = build_vars.read_text(encoding="utf-8")
    new_txt = txt
    id_matched = False
    hash_matched = False

    if api_id.isdigit() and api_hash:
        new_txt, id_n = re.subn(
            r"(public\s+static\s+(?:final\s+)?int\s+APP_ID\s*=\s*)[^;]+;",
            rf"\g<1>{api_id};",
            new_txt,
        )
        escaped_hash = api_hash.replace("\\", "\\\\").replace('"', '\\"')
        new_txt, hash_n = re.subn(
            r'(public\s+static\s+(?:final\s+)?String\s+APP_HASH\s*=\s*)"[^"]*";',
            rf'\g<1>"{escaped_hash}";',
            new_txt,
        )
        id_matched = id_n > 0
        hash_matched = hash_n > 0
    elif need_creds:
        tracker.record(
            "build_vars_credentials",
            "MISSED",
            "TELEGRAM_API_ID must be numeric and both ID+HASH must be provided",
            critical=True,
        )
        return

    new_txt, upd_n = re.subn(
        r"(public\s+static\s+boolean\s+CHECK_UPDATES\s*=\s*)true;",
        r"\g<1>false;",
        new_txt,
    )

    if new_txt != txt:
        if not safe_write_java(build_vars, txt, new_txt, "BuildVars credentials & update check"):
            tracker.record("build_vars_credentials", "MISSED", "failed to write BuildVars.java", critical=need_creds)
            return

    if need_creds:
        if id_matched and hash_matched:
            tracker.record("build_vars_credentials", "PATCHED", "injected API_ID & API_HASH", critical=True)
        else:
            tracker.record(
                "build_vars_credentials",
                "MISSED",
                f"APP_ID matched={id_matched}, APP_HASH matched={hash_matched}",
                critical=True,
            )
    else:
        detail = "disabled CHECK_UPDATES" if upd_n > 0 else "no API env vars provided"
        tracker.record("build_vars_credentials", "SKIPPED", detail, critical=False)


def patch_google_services(tg_root: Path, has_gs: bool) -> None:
    app_gradle = tg_root / "TMessagesProj_App/build.gradle"
    library_gradle = tg_root / "TMessagesProj/build.gradle"
    if library_gradle.is_file():
        txt = library_gradle.read_text(encoding="utf-8")
        new_txt = re.sub(
            r"""^\s*apply\s+plugin:\s*['"]com\.google\.gms\.google-services['"]\s*$""",
            "// apply plugin: 'com.google.gms.google-services' (disabled: Android library module)",
            txt,
            flags=re.MULTILINE,
        )
        if new_txt != txt:
            library_gradle.write_text(new_txt, encoding="utf-8")
            log("INFO", "Disabled google-services plugin in TMessagesProj library module")
    if has_gs:
        log("OK", "Using provided google-services.json")
        return
    if not app_gradle.is_file():
        return
    txt = app_gradle.read_text(encoding="utf-8")
    new_txt = re.sub(
        r"""^\s*apply\s+plugin:\s*['"]com\.google\.gms\.google-services['"]\s*$""",
        "// apply plugin: 'com.google.gms.google-services' (disabled: secret missing)",
        txt,
        flags=re.MULTILINE,
    )
    new_txt = re.sub(
        r"""^\s*id\s*\(?\s*['"]com\.google\.gms\.google-services['"]\s*\)?\s*$""",
        "// id 'com.google.gms.google-services' (disabled: secret missing)",
        new_txt,
        flags=re.MULTILINE,
    )
    if new_txt != txt:
        app_gradle.write_text(new_txt, encoding="utf-8")
        log("WARN", "google-services.json missing; disabled google-services plugin so build continues")


def patch_abi_filters(tg_root: Path) -> None:
    abi = os.environ.get("ABI_FILTERS", "").strip()
    if abi != "arm64-v8a":
        return
    for rel in ("TMessagesProj/build.gradle", "TMessagesProj_App/build.gradle"):
        p = tg_root / rel
        if not p.is_file():
            continue
        txt = p.read_text(encoding="utf-8")
        new_txt = re.sub(
            r'abiFilters\s+"armeabi-v7a"\s*,\s*"arm64-v8a"\s*,\s*"x86"\s*,\s*"x86_64"',
            'abiFilters "arm64-v8a"',
            txt,
        )
        if new_txt != txt:
            p.write_text(new_txt, encoding="utf-8")
            log("OK", f"Narrowed abiFilters in {rel} to arm64-v8a")


def patch_signing_gradle(tg_root: Path) -> None:
    app_gradle = tg_root / "TMessagesProj_App/build.gradle"
    if not app_gradle.is_file():
        return
    txt = app_gradle.read_text(encoding="utf-8")
    if "SERGRAM_SIGNING_CONFIG" in txt:
        log("SKIP", "TMessagesProj_App/build.gradle signing already patched")
        return

    store_file = os.environ.get("SERGRAM_STORE_FILE", "").strip()
    build_ver = os.environ.get("SERGRAM_BUILD_VERSION", "").strip()
    version_override = ""
    if build_ver:
        safe_ver = build_ver.replace('"', "").replace("'", "")
        version_override = f'\n    defaultConfig {{\n        versionName "{safe_ver}"\n    }}'

    if not store_file:
        if version_override:
            app_gradle.write_text(txt + f"\n// SERGRAM_SIGNING_CONFIG\nandroid {{{version_override}\n}}\n", encoding="utf-8")
            log("INFO", "No SERGRAM_STORE_FILE set; applied versionName only")
        else:
            log("INFO", "No SERGRAM_STORE_FILE set; leaving upstream signingConfigs untouched")
        return

    injection = f"""
// SERGRAM_SIGNING_CONFIG
android {{{version_override}
    signingConfigs {{
        sergramRelease {{
            storeFile file(System.getenv('SERGRAM_STORE_FILE'))
            storePassword System.getenv('SERGRAM_STORE_PASSWORD') ?: ''
            keyAlias System.getenv('SERGRAM_KEY_ALIAS') ?: ''
            keyPassword System.getenv('SERGRAM_KEY_PASSWORD') ?: ''
        }}
    }}
    buildTypes {{
        release {{
            signingConfig signingConfigs.sergramRelease
        }}
        debug {{
            signingConfig signingConfigs.sergramRelease
        }}
    }}
}}
"""
    app_gradle.write_text(txt + "\n" + injection, encoding="utf-8")
    log("OK", "Configured release signing from existing GitHub Secrets")


def replace_launcher_icons(tg_root: Path, logo_path: Path) -> None:
    if not logo_path.is_file():
        log("WARN", f"Logo not found at {logo_path}; keeping default icon")
        return
    try:
        from PIL import Image
    except ImportError:
        log("WARN", "Pillow not installed; skipping icon resize")
        return

    res_dir = tg_root / "TMessagesProj/src/main/res"
    sizes = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    fg_sizes = {
        "mipmap-mdpi": 108,
        "mipmap-hdpi": 162,
        "mipmap-xhdpi": 216,
        "mipmap-xxhdpi": 324,
        "mipmap-xxxhdpi": 432,
    }
    img = Image.open(logo_path).convert("RGBA")
    updated = 0

    for folder, px in sizes.items():
        d = res_dir / folder
        if not d.is_dir():
            continue
        icon = img.resize((px, px), Image.Resampling.LANCZOS)
        for name in ("ic_launcher.png", "ic_launcher_round.png"):
            target = d / name
            if target.exists():
                icon.save(target, "PNG")
                updated += 1

    for folder, px in fg_sizes.items():
        d = res_dir / folder
        if not d.is_dir():
            continue
        for fg_name in ("icon_foreground.png", "icon_foreground_sa.png"):
            target = d / fg_name
            if target.exists():
                canvas = Image.new("RGBA", (px, px), (0, 0, 0, 0))
                inner = int(px * 0.68)
                resized = img.resize((inner, inner), Image.Resampling.LANCZOS)
                offset = (px - inner) // 2
                canvas.paste(resized, (offset, offset), resized)
                canvas.save(target, "PNG")
                updated += 1

    for bg_name in ("icon_background.xml", "icon_background_sa.xml"):
        bg = res_dir / "drawable" / bg_name
        if bg.is_file():
            bg.write_text(
                '<?xml version="1.0" encoding="utf-8"?>\n'
                '<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">\n'
                '    <solid android:color="#000000" />\n'
                '</shape>\n',
                encoding="utf-8",
            )
            updated += 1

    # Splash logo assets so Android 12+ system splash & animated intro display SerGram logo
    nodpi_dir = res_dir / "drawable-nodpi"
    nodpi_dir.mkdir(parents=True, exist_ok=True)
    splash_canvas = Image.new("RGBA", (288, 288), (0, 0, 0, 0))
    splash_inner = int(288 * 0.66)
    splash_resized = img.resize((splash_inner, splash_inner), Image.Resampling.LANCZOS)
    splash_off = (288 - splash_inner) // 2
    splash_canvas.paste(splash_resized, (splash_off, splash_off), splash_resized)
    splash_canvas.save(nodpi_dir / "sergram_splash_logo.png", "PNG")
    updated += 1

    for d_folder in res_dir.glob("drawable*"):
        if not d_folder.is_dir():
            continue
        for sp_name in ("tg_splash_320.png", "tg_splash_320.webp", "ic_splash_logo.png"):
            target = d_folder / sp_name
            if target.is_file():
                fmt = "WEBP" if sp_name.endswith(".webp") else "PNG"
                splash_canvas.save(target, fmt)
                updated += 1

    log("OK", f"Applied SerGram launcher & splash icon assets ({updated} files updated)")


def patch_splash_and_intro(tg_root: Path, tracker: HookTracker) -> None:
    res_dir = tg_root / "TMessagesProj/src/main/res"
    style_patched = 0
    for rel in ("values/styles.xml", "values-v31/styles.xml"):
        p = res_dir / rel
        if not p.is_file():
            continue
        txt = p.read_text(encoding="utf-8", errors="replace")
        orig = txt
        m_style = re.search(r'(<style\s+name="Theme\.TMessages\.Start"[^>]*>)(.*?)(</style>)', txt, flags=re.DOTALL)
        if m_style:
            block = m_style.group(2)
            block = re.sub(
                r'(<item\s+name="android:colorBackground">)[^<]*(</item>)',
                r"\g<1>@android:color/black\g<2>",
                block,
            )
            block = re.sub(
                r'(<item\s+name="android:windowBackground">)[^<]*(</item>)',
                r"\g<1>@android:color/black\g<2>",
                block,
            )
            block = re.sub(
                r'(<item\s+name="android:windowSplashScreenBackground">)[^<]*(</item>)',
                r"\g<1>@android:color/black\g<2>",
                block,
            )
            block = re.sub(
                r'(<item\s+name="android:windowSplashScreenAnimatedIcon">)[^<]*(</item>)',
                r"\g<1>@drawable/sergram_splash_logo\g<2>",
                block,
            )
            txt = txt[:m_style.start(2)] + block + txt[m_style.end(2):]
        if txt != orig:
            p.write_text(txt, encoding="utf-8")
            style_patched += 1

    launch_path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java"
    intro_st = "MISSED"
    if launch_path.is_file():
        orig = launch_path.read_text(encoding="utf-8")
        if "SERGRAM_INTRO_OVERLAY" in orig:
            intro_st = "SKIPPED"
        else:
            m = re.search(r"([ \t]*setContentView\(frameLayout\);)", orig)
            if m:
                txt = orig[:m.end()] + "\n        /* SERGRAM_INTRO_OVERLAY */\n        com.sergram.SerGramConfig.showIntroOverlay(this);" + orig[m.end():]
                if safe_write_java(launch_path, orig, txt, "LaunchActivity animated SerGram intro splash"):
                    intro_st = "PATCHED"

    if intro_st in ("PATCHED", "SKIPPED"):
        detail = f"overlay={intro_st}, styles_updated={style_patched}"
        tracker.record("splash_intro", intro_st, detail)
    else:
        tracker.record("splash_intro", "MISSED", f"overlay={intro_st}, styles_updated={style_patched}")


def copy_sergram_sources(tg_root: Path, overlay_dir: Path) -> None:
    dest = tg_root / "TMessagesProj/src/main/java/com/sergram"
    dest.mkdir(parents=True, exist_ok=True)
    for src in OVERLAY_JAVA_FILES:
        shutil.copy2(overlay_dir / src, dest / src)
    log("OK", f"Copied {', '.join(OVERLAY_JAVA_FILES)} into TMessagesProj")


def inject_after_method_open(text: str, pattern: str, snippet: str, marker: str) -> tuple[str, str]:
    if marker in text:
        return text, "SKIPPED"
    match = re.search(pattern, text, flags=re.DOTALL)
    if not match:
        return text, "MISSED"
    pos = match.end()
    new_text = text[:pos] + f"\n        /* {marker} */\n        {snippet}\n" + text[pos:]
    return new_text, "PATCHED"


def _detect_edit_cache_lookup(mc_text: str, is_channel: bool) -> str | None:
    """
    Returns a compile-safe Java snippet that sets `String sgOldText` from the cached
    message BEFORE Telegram overwrites it, or None if the cache structure is unrecognized.
    """
    if re.search(r"\bSparseArray\s*<\s*MessageObject\s*>\s*\[\s*\]\s+messagesDict\b", mc_text):
        slot = "1" if is_channel else "0"
        return (
            f"String sgOldText = null;\n"
            f"                    if (messagesDict != null && messagesDict.length > {slot} && messagesDict[{slot}] != null) {{\n"
            f"                        MessageObject sgOldObj = messagesDict[{slot}].get(sgMsg.id);\n"
            f"                        if (sgOldObj != null && sgOldObj.messageOwner != null) {{ sgOldText = sgOldObj.messageOwner.message; }}\n"
            f"                    }}"
        )
    if re.search(r"\bLongSparseArray\s*<\s*SparseArray\s*<\s*MessageObject\s*>\s*>\s+dialogMessagesByIds\b", mc_text):
        return (
            "String sgOldText = null;\n"
            "                    SparseArray<MessageObject> sgDlgMap = dialogMessagesByIds.get(sgDid);\n"
            "                    if (sgDlgMap != null) {\n"
            "                        MessageObject sgOldObj = sgDlgMap.get(sgMsg.id);\n"
            "                        if (sgOldObj != null && sgOldObj.messageOwner != null) { sgOldText = sgOldObj.messageOwner.message; }\n"
            "                    }"
        )
    if re.search(r"\bLongSparseArray\s*<\s*MessageObject\s*>\s+dialogMessage\b", mc_text):
        return (
            "String sgOldText = null;\n"
            "                    MessageObject sgOldObj = dialogMessage.get(sgDid);\n"
            "                    if (sgOldObj != null && sgOldObj.messageOwner != null && sgOldObj.getId() == sgMsg.id) {\n"
            "                        sgOldText = sgOldObj.messageOwner.message;\n"
            "                    }"
        )
    if (
        re.search(r"\bSparseArray\s*<\s*MessageObject\s*>\s+dialogMessagesByIds\b", mc_text)
        and re.search(r"\bLongSparseArray\s*<\s*ArrayList\s*<\s*MessageObject\s*>\s*>\s+dialogMessage\b", mc_text)
    ):
        return (
            "String sgOldText = null;\n"
            "                    MessageObject sgOldObj = dialogMessagesByIds.get(sgMsg.id);\n"
            "                    if (sgOldObj != null && sgOldObj.getDialogId() == sgDid && sgOldObj.messageOwner != null) {\n"
            "                        sgOldText = sgOldObj.messageOwner.message;\n"
            "                    } else {\n"
            "                        ArrayList<MessageObject> sgList = dialogMessage.get(sgDid);\n"
            "                        if (sgList != null) {\n"
            "                            for (int sgI = 0; sgI < sgList.size(); sgI++) {\n"
            "                                MessageObject sgCand = sgList.get(sgI);\n"
            "                                if (sgCand != null && sgCand.getId() == sgMsg.id && sgCand.messageOwner != null) {\n"
            "                                    sgOldText = sgCand.messageOwner.message;\n"
            "                                    break;\n"
            "                                }\n"
            "                            }\n"
            "                        }\n"
            "                    }"
        )
    return None


def patch_messages_controller(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java"
    if not path.is_file():
        for name in (
            "hide_read", "hide_played_media", "hide_post_views", "hide_typing",
            "block_ads", "hide_proxy_sponsor", "hide_premium", "disable_sensitive",
            "unlimited_fav_stickers", "bypass_noforwards_chat",
            "anti_delete_private", "anti_delete_channel",
            "track_edits_private", "track_edits_channel", "hide_online",
        ):
            tracker.record(name, "MISSED", "MessagesController.java not found")
        return

    orig = path.read_text(encoding="utf-8")
    txt = orig

    # Ghost mode: hide read receipts — extract actual first parameter name (did / dialogId / etc.)
    if "SERGRAM_HIDE_READ" in txt:
        tracker.record("hide_read", "SKIPPED", "already patched")
    else:
        m = re.search(
            r"public\s+void\s+markDialogAsRead\s*\(\s*(?:(?:final|@[A-Za-z0-9_]+)\s+)*long\s+(\w+)\s*,[^)]*\)\s*\{",
            txt,
            flags=re.DOTALL,
        )
        if m:
            param_name = m.group(1)
            pos = m.end()
            txt = (
                txt[:pos]
                + f"\n        /* SERGRAM_HIDE_READ */\n        if (com.sergram.SerGramConfig.shouldHideReadFor({param_name})) {{ return; }}\n"
                + txt[pos:]
            )
            tracker.record("hide_read", "PATCHED", f"param={param_name}")
        else:
            tracker.record("hide_read", "MISSED", "markDialogAsRead signature not matched")

    # Ghost mode: hide typing / chat actions (supports both void and boolean return types)
    if "SERGRAM_HIDE_TYPING" in txt:
        tracker.record("hide_typing", "SKIPPED", "already patched")
    else:
        typing_hits = 0
        def _inject_typing(m: re.Match[str]) -> str:
            nonlocal typing_hits
            typing_hits += 1
            ret_stmt = "return false;" if m.group(1) == "boolean" else "return;"
            return (
                f"{m.group(0)}\n"
                "        /* SERGRAM_HIDE_TYPING */\n"
                f"        if (com.sergram.SerGramConfig.shouldHideTyping()) {{ {ret_stmt} }}\n"
            )
        txt = re.sub(
            r"public\s+(void|boolean)\s+sendTyping\s*\([^)]*\)\s*\{",
            _inject_typing,
            txt,
            flags=re.DOTALL,
        )
        tracker.record("hide_typing", "PATCHED" if typing_hits > 0 else "MISSED", f"{typing_hits} overload(s)" if typing_hits else "sendTyping signature not matched")

    # Ad blocker: skip sponsored messages fetch (handles SponsoredMessagesInfo, TLRPC.*, int, void)
    if "SERGRAM_BLOCK_ADS" in txt:
        tracker.record("block_ads", "SKIPPED", "already patched")
    else:
        m = re.search(
            r"public\s+(void|SponsoredMessagesInfo|TLRPC\.[A-Za-z0-9_]+|int)\s+getSponsoredMessages\s*\([^)]*\)\s*\{",
            txt,
            flags=re.DOTALL,
        )
        if m:
            ret_type = m.group(1)
            if ret_type == "SponsoredMessagesInfo":
                ret_block = (
                    "if (com.sergram.SerGramConfig.shouldBlockAds()) {\n"
                    "            SponsoredMessagesInfo sgEmpty = new SponsoredMessagesInfo();\n"
                    "            sgEmpty.messages = new ArrayList<>();\n"
                    "            sgEmpty.loading = false;\n"
                    "            sgEmpty.loadTime = SystemClock.elapsedRealtime();\n"
                    "            return sgEmpty;\n"
                    "        }"
                )
            elif ret_type == "void":
                ret_block = "if (com.sergram.SerGramConfig.shouldBlockAds()) { return; }"
            elif ret_type == "int":
                ret_block = "if (com.sergram.SerGramConfig.shouldBlockAds()) { return 0; }"
            else:
                ret_block = "if (com.sergram.SerGramConfig.shouldBlockAds()) { return null; }"
            pos = m.end()
            txt = txt[:pos] + f"\n        /* SERGRAM_BLOCK_ADS */\n        {ret_block}\n" + txt[pos:]
            tracker.record("block_ads", "PATCHED", f"return={ret_type}")
        else:
            tracker.record("block_ads", "MISSED", "getSponsoredMessages signature not matched")

    # Hide all Premium promos & locked-feature purchase prompts
    if "SERGRAM_HIDE_PREMIUM_FEAT" in txt and "SERGRAM_HIDE_PREMIUM_BUY" in txt:
        tracker.record("hide_premium", "SKIPPED", "already patched")
    else:
        txt, st_pf = inject_after_method_open(
            txt,
            r"public\s+boolean\s+premiumFeaturesBlocked\s*\(\s*\)\s*\{",
            "if (com.sergram.SerGramConfig.shouldHidePremium()) { return true; }",
            "SERGRAM_HIDE_PREMIUM_FEAT",
        )
        txt, st_pb = inject_after_method_open(
            txt,
            r"public\s+boolean\s+premiumPurchaseBlocked\s*\(\s*\)\s*\{",
            "if (com.sergram.SerGramConfig.shouldHidePremium()) { return true; }",
            "SERGRAM_HIDE_PREMIUM_BUY",
        )
        if st_pf in ("PATCHED", "SKIPPED") and st_pb in ("PATCHED", "SKIPPED"):
            tracker.record("hide_premium", "PATCHED", "premiumFeaturesBlocked + premiumPurchaseBlocked")
        elif st_pf in ("PATCHED", "SKIPPED") or st_pb in ("PATCHED", "SKIPPED"):
            tracker.record("hide_premium", "PATCHED", f"features={st_pf}, purchase={st_pb}")
        else:
            tracker.record("hide_premium", "MISSED", "premium*Blocked methods not matched")

    # Bypass chat no-forwards restriction
    txt, st = inject_after_method_open(
        txt,
        r"public\s+boolean\s+isChatNoForwards\s*\([^)]*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldBypassNoForwards()) { return false; }",
        "SERGRAM_BYPASS_NOFORWARDS_CHAT",
    )
    tracker.record("bypass_noforwards_chat", st)

    # Ghost mode: hide played voice/video notes and one-time secret media read receipts
    txt, st_pm = inject_after_method_open(
        txt,
        r"public\s+void\s+markMessageContentAsRead\s*\(\s*MessageObject\s+(\w+)\s*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldHidePlayedMedia()) { return; }",
        "SERGRAM_HIDE_PLAYED_MEDIA",
    )
    tracker.record("hide_played_media", st_pm)

    # Ghost mode: hide channel post views queue
    txt, st_pv = inject_after_method_open(
        txt,
        r"public\s+void\s+addToViewsQueue\s*\(\s*MessageObject\s+\w+\s*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldHidePostViews()) { return; }",
        "SERGRAM_HIDE_POST_VIEWS",
    )
    tracker.record("hide_post_views", st_pv)

    # Anonymity: disable sensitive content client-side filter
    txt, st_sens = inject_after_method_open(
        txt,
        r"public\s+boolean\s+isSensitive\s*\([^)]*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldDisableSensitiveFilter()) { return false; }",
        "SERGRAM_DISABLE_SENSITIVE",
    )
    tracker.record("disable_sensitive", st_sens)

    # Ads: hide pinned proxy sponsor dialog
    txt, st_ps = inject_after_method_open(
        txt,
        r"public\s+boolean\s+isPromoDialog\s*\([^)]*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldHideProxySponsor()) { return false; }",
        "SERGRAM_HIDE_PROXY_SPONSOR",
    )
    tracker.record("hide_proxy_sponsor", st_ps)

    # Limits: raise local favorite/recent stickers & GIF caps
    if "SERGRAM_UNLIMITED_STICKERS" in txt:
        tracker.record("unlimited_fav_stickers", "SKIPPED", "already patched")
    else:
        m_lim = re.search(r'(maxFaveStickersCount\s*=\s*mainPreferences\.getInt\([^;]+;)', txt)
        if m_lim:
            inject_lim = (
                "\n        /* SERGRAM_UNLIMITED_STICKERS */\n"
                "        if (com.sergram.SerGramConfig.shouldUnlimitedFavStickers()) {\n"
                "            maxRecentGifsCount = 500;\n"
                "            maxRecentStickersCount = 200;\n"
                "            maxFaveStickersCount = 100;\n"
                "        }"
            )
            txt = txt[:m_lim.end()] + inject_lim + txt[m_lim.end():]
            tracker.record("unlimited_fav_stickers", "PATCHED", "raised local GIF/sticker caps")
        else:
            tracker.record("unlimited_fav_stickers", "MISSED", "maxFaveStickersCount load not matched")

    # Slice strictly inside processUpdateArray so helper methods (getUpdatePts, etc.) are never patched.
    m_pua = re.search(r"public\s+boolean\s+processUpdateArray\s*\(", txt)
    pua_start = m_pua.start() if m_pua else 0
    prefix = txt[:pua_start]
    body = txt[pua_start:]

    has_flat_by_ids = bool(re.search(r"\bSparseArray\s*<\s*MessageObject\s*>\s+dialogMessagesByIds\b", orig))

    # Anti-delete: private chats & basic groups (account-wide sequential msg IDs)
    if "SERGRAM_ANTI_DELETE_PM" in body:
        tracker.record("anti_delete_private", "SKIPPED", "already patched")
    else:
        pm_del_body = (
            "MessageObject sgOldObj = dialogMessagesByIds.get(sgId); "
            "if (sgOldObj != null && sgOldObj.isOut() && !com.sergram.SerGramConfig.shouldSaveMyOwnDeleted()) { continue; } "
            "if (sgOldObj != null && sgOldObj.messageOwner != null && !(sgOldObj.messageOwner.peer_id instanceof TLRPC.TL_peerChannel)) { sgOldText = sgOldObj.messageOwner.message; }"
            if has_flat_by_ids
            else ""
        )
        body, n = re.subn(
            r"(else\s+)?if\s*\(\s*(baseUpdate|update)\s+instanceof\s+(TL_update|TLRPC)\.TL_updateDeleteMessages\s*\)\s*\{",
            lambda m: (
                f"{m.group(0)}\n"
                "                /* SERGRAM_ANTI_DELETE_PM */\n"
                "                if (com.sergram.SerGramConfig.shouldKeepDeleted()) {\n"
                f"                    {m.group(3)}.TL_updateDeleteMessages sgDel = ({m.group(3)}.TL_updateDeleteMessages) {m.group(2)};\n"
                "                    boolean sgAnyKept = false;\n"
                f"                    if (sgDel.messages != null) {{ for (int sgId : sgDel.messages) {{ String sgOldText = null; {pm_del_body} com.sergram.SerGramConfig.markPrivateMessageDeleted(sgId, sgOldText); sgAnyKept = true; }} }}\n"
                "                    if (sgAnyKept) { continue; }\n"
                "                }"
            ),
            body,
            count=1,
        )
        tracker.record("anti_delete_private", "PATCHED" if n > 0 else "MISSED", "inside processUpdateArray + text snapshot + own-msg guard" if (n and has_flat_by_ids) else ("inside processUpdateArray" if n else "TL_updateDeleteMessages not matched"))

    # Anti-delete: channels & supergroups (scoped by -channel_id)
    if "SERGRAM_ANTI_DELETE_CH" in body:
        tracker.record("anti_delete_channel", "SKIPPED", "already patched")
    else:
        ch_del_body = (
            "MessageObject sgOldObj = dialogMessagesByIds.get(sgId); "
            "if (sgOldObj != null && sgOldObj.isOut() && !com.sergram.SerGramConfig.shouldSaveMyOwnDeleted()) { continue; } "
            "if (sgOldObj != null && sgOldObj.getDialogId() == -sgDel.channel_id && sgOldObj.messageOwner != null) { sgOldText = sgOldObj.messageOwner.message; }"
            if has_flat_by_ids
            else ""
        )
        body, n = re.subn(
            r"(else\s+)?if\s*\(\s*(baseUpdate|update)\s+instanceof\s+(TL_update|TLRPC)\.TL_updateDeleteChannelMessages\s*\)\s*\{",
            lambda m: (
                f"{m.group(0)}\n"
                "                /* SERGRAM_ANTI_DELETE_CH */\n"
                "                if (com.sergram.SerGramConfig.shouldKeepDeleted()) {\n"
                f"                    {m.group(3)}.TL_updateDeleteChannelMessages sgDel = ({m.group(3)}.TL_updateDeleteChannelMessages) {m.group(2)};\n"
                "                    boolean sgAnyKept = false;\n"
                f"                    if (sgDel.messages != null) {{ for (int sgId : sgDel.messages) {{ String sgOldText = null; {ch_del_body} com.sergram.SerGramConfig.markChannelMessageDeleted(-sgDel.channel_id, sgId, sgOldText); sgAnyKept = true; }} }}\n"
                "                    if (sgAnyKept) { continue; }\n"
                "                }"
            ),
            body,
            count=1,
        )
        tracker.record("anti_delete_channel", "PATCHED" if n > 0 else "MISSED", "inside processUpdateArray + text snapshot + own-msg guard" if (n and has_flat_by_ids) else ("inside processUpdateArray" if n else "TL_updateDeleteChannelMessages not matched"))

    # Edit history tracking: read OLD cached message text BEFORE Telegram overwrites it
    pm_lookup = _detect_edit_cache_lookup(orig, is_channel=False)
    ch_lookup = _detect_edit_cache_lookup(orig, is_channel=True)
    if "SERGRAM_TRACK_EDIT_PM" in body and "SERGRAM_TRACK_EDIT_CH" in body:
        tracker.record("track_edits_private", "SKIPPED", "already patched")
        tracker.record("track_edits_channel", "SKIPPED", "already patched")
    elif pm_lookup is None or ch_lookup is None:
        if "SERGRAM_TRACK_EDIT_PM" not in body:
            tracker.record("track_edits_private", "MISSED", "no recognized message cache field")
        else:
            tracker.record("track_edits_private", "SKIPPED", "already patched")
        if "SERGRAM_TRACK_EDIT_CH" not in body:
            tracker.record("track_edits_channel", "MISSED", "no recognized message cache field")
        else:
            tracker.record("track_edits_channel", "SKIPPED", "already patched")
    else:
        combined_n = 0
        body, combined_n = re.subn(
            r"(else\s+)?if\s*\(\s*(baseUpdate|update)\s+instanceof\s+(TL_update|TLRPC)\.TL_updateEditChannelMessage\s*\|\|\s*\2\s+instanceof\s+\3\.TL_updateEditMessage\s*\)\s*\{",
            lambda m: (
                f"{m.group(0)}\n"
                "                /* SERGRAM_TRACK_EDIT_PM */\n"
                "                /* SERGRAM_TRACK_EDIT_CH */\n"
                "                if (com.sergram.SerGramConfig.shouldTrackEdits()) {\n"
                f"                    TLRPC.Message sgMsg = ({m.group(2)} instanceof {m.group(3)}.TL_updateEditChannelMessage)\n"
                f"                        ? (({m.group(3)}.TL_updateEditChannelMessage) {m.group(2)}).message\n"
                f"                        : (({m.group(3)}.TL_updateEditMessage) {m.group(2)}).message;\n"
                "                    if (sgMsg != null && sgMsg.message != null) {\n"
                "                        long sgDid = MessageObject.getDialogId(sgMsg);\n"
                f"                        {pm_lookup}\n"
                "                        com.sergram.SerGramConfig.recordEdit(sgDid, sgMsg.id, sgOldText, sgMsg.message);\n"
                "                    }\n"
                "                }"
            ),
            body,
            count=1,
        )
        if combined_n > 0:
            tracker.record("track_edits_private", "PATCHED", "combined TL_updateEdit handler")
            tracker.record("track_edits_channel", "PATCHED", "combined TL_updateEdit handler")
        else:
            if "SERGRAM_TRACK_EDIT_PM" in body:
                tracker.record("track_edits_private", "SKIPPED", "already patched")
            else:
                body, n = re.subn(
                    r"(else\s+)?if\s*\(\s*(baseUpdate|update)\s+instanceof\s+(TL_update|TLRPC)\.TL_updateEditMessage\s*\)\s*\{",
                    lambda m: (
                        f"{m.group(0)}\n"
                        "                /* SERGRAM_TRACK_EDIT_PM */\n"
                        "                if (com.sergram.SerGramConfig.shouldTrackEdits()) {\n"
                        f"                    TLRPC.Message sgMsg = (({m.group(3)}.TL_updateEditMessage) {m.group(2)}).message;\n"
                        "                    if (sgMsg != null && sgMsg.message != null) {\n"
                        "                        long sgDid = MessageObject.getDialogId(sgMsg);\n"
                        f"                        {pm_lookup}\n"
                        "                        com.sergram.SerGramConfig.recordEdit(sgDid, sgMsg.id, sgOldText, sgMsg.message);\n"
                        "                    }\n"
                        "                }"
                    ),
                    body,
                    count=1,
                )
                tracker.record("track_edits_private", "PATCHED" if n > 0 else "MISSED")

            if "SERGRAM_TRACK_EDIT_CH" in body:
                tracker.record("track_edits_channel", "SKIPPED", "already patched")
            else:
                body, n = re.subn(
                    r"(else\s+)?if\s*\(\s*(baseUpdate|update)\s+instanceof\s+(TL_update|TLRPC)\.TL_updateEditChannelMessage\s*\)\s*\{",
                    lambda m: (
                        f"{m.group(0)}\n"
                        "                /* SERGRAM_TRACK_EDIT_CH */\n"
                        "                if (com.sergram.SerGramConfig.shouldTrackEdits()) {\n"
                        f"                    TLRPC.Message sgMsg = (({m.group(3)}.TL_updateEditChannelMessage) {m.group(2)}).message;\n"
                        "                    if (sgMsg != null && sgMsg.message != null) {\n"
                        "                        long sgDid = MessageObject.getDialogId(sgMsg);\n"
                        f"                        {ch_lookup}\n"
                        "                        com.sergram.SerGramConfig.recordEdit(sgDid, sgMsg.id, sgOldText, sgMsg.message);\n"
                        "                    }\n"
                        "                }"
                    ),
                    body,
                    count=1,
                )
                tracker.record("track_edits_channel", "PATCHED" if n > 0 else "MISSED")

    txt = prefix + body

    # Ghost mode: stay offline
    if "SERGRAM_HIDE_ONLINE" in txt:
        tracker.record("hide_online", "SKIPPED", "already patched")
    else:
        txt, n = re.subn(
            r"(req\.offline\s*=\s*false;)",
            r"req.offline = com.sergram.SerGramConfig.shouldHideOnline(); /* SERGRAM_HIDE_ONLINE */",
            txt,
        )
        tracker.record("hide_online", "PATCHED" if n > 0 else "MISSED", f"{n} site(s)" if n else "")

    if txt != orig:
        if not safe_write_java(path, orig, txt, "MessagesController privacy, anti-delete, edit & bypass hooks"):
            for name in (
                "hide_read", "hide_played_media", "hide_post_views", "hide_typing",
                "block_ads", "hide_proxy_sponsor", "hide_premium", "disable_sensitive",
                "unlimited_fav_stickers", "bypass_noforwards_chat",
                "anti_delete_private", "anti_delete_channel",
                "track_edits_private", "track_edits_channel", "hide_online",
            ):
                if tracker.results[name].status == "PATCHED":
                    tracker.record(name, "MISSED", "brace check reverted file")


def patch_message_object(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/MessageObject.java"
    if not path.is_file():
        tracker.record("bypass_noforwards_msg", "MISSED", "MessageObject.java not found")
        tracker.record("msg_text_hook", "MISSED", "MessageObject.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig

    if "SERGRAM_BYPASS_NOFORWARDS_MSG" in txt:
        tracker.record("bypass_noforwards_msg", "SKIPPED", "already patched")
    else:
        txt, n = re.subn(
            r"if\s*\(\s*messageOwner\.noforwards\s*\)\s*\{",
            "if (messageOwner.noforwards && !com.sergram.SerGramConfig.shouldBypassNoForwards()) { /* SERGRAM_BYPASS_NOFORWARDS_MSG */",
            txt,
        )
        tracker.record("bypass_noforwards_msg", "PATCHED" if n > 0 else "MISSED", f"{n} site(s)" if n else "")

    if "SERGRAM_MSG_TEXT_FILTER" in txt:
        tracker.record("msg_text_hook", "SKIPPED", "already patched")
    else:
        m_null = re.search(
            r"([ \t]*if\s*\(\s*messageText\s*==\s*null\s*\)\s*\{\s*messageText\s*=\s*\"\"\s*;\s*\})(?=\s*isEmbedVideoCached\s*=)",
            txt,
        )
        if m_null is None:
            all_nulls = list(re.finditer(
                r"([ \t]*if\s*\(\s*messageText\s*==\s*null\s*\)\s*\{\s*messageText\s*=\s*\"\"\s*;\s*\})",
                txt,
            ))
            m_null = all_nulls[-1] if all_nulls else None
        if m_null:
            pos = m_null.end()
            inject = (
                "\n        /* SERGRAM_MSG_TEXT_FILTER */\n"
                "        if (messageOwner != null && messageText.length() > 0) {\n"
                "            boolean sgIsChannel = (messageOwner.peer_id instanceof TLRPC.TL_peerChannel);\n"
                "            CharSequence sgOut = com.sergram.SerGramConfig.formatMessageText(getDialogId(), getId(), sgIsChannel, messageText);\n"
                "            if (sgOut != null && sgOut != messageText) {\n"
                "                messageText = sgOut;\n"
                "            }\n"
                "        }\n"
            )
            txt = txt[:pos] + inject + txt[pos:]
            tracker.record("msg_text_hook", "PATCHED", "post-assembly hook with styled deleted badge & TL_peerChannel separation")
        else:
            txt, n = re.subn(
                r"(messageText\s*=\s*messageOwner\.message;)",
                r"messageText = com.sergram.SerGramConfig.formatMessageText(getDialogId(), getId(), (messageOwner.peer_id instanceof TLRPC.TL_peerChannel), messageOwner.message); /* SERGRAM_MSG_TEXT_FILTER */",
                txt,
            )
            tracker.record("msg_text_hook", "PATCHED" if n > 0 else "MISSED", f"{n} assignment(s)" if n else "")

    if txt != orig:
        if not safe_write_java(path, orig, txt, "MessageObject noforwards, deleted badge & filters"):
            for name in ("bypass_noforwards_msg", "msg_text_hook"):
                if tracker.results[name].status == "PATCHED":
                    tracker.record(name, "MISSED", "brace check reverted file")


def patch_flag_secure(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/FlagSecureReason.java"
    if not path.is_file():
        tracker.record("allow_screenshots", "MISSED", "FlagSecureReason.java not found")
        tracker.record("streamer_mode", "MISSED", "FlagSecureReason.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt, st = inject_after_method_open(
        orig,
        r"public\s+static\s+boolean\s+isSecuredNow\s*\([^)]*\)\s*\{",
        "if (com.sergram.SerGramConfig.isStreamerMode()) { return true; } if (com.sergram.SerGramConfig.isAllowScreenshots()) { return false; }",
        "SERGRAM_ALLOW_SCREENSHOTS",
    )
    if txt != orig and not safe_write_java(path, orig, txt, "FlagSecureReason streamer mode & allow screenshots"):
        st = "MISSED"
    tracker.record("allow_screenshots", st)
    tracker.record("streamer_mode", st)


def patch_send_messages_helper(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/SendMessagesHelper.java"
    if not path.is_file():
        for name in ("send_hook", "send_scheduled_ghost", "disable_link_previews", "confirm_sticker", "forward_no_quote"):
            tracker.record(name, "MISSED", "SendMessagesHelper.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig

    if "SERGRAM_SEND_HOOK" in txt:
        tracker.record("send_hook", "SKIPPED", "already patched")
        tracker.record("send_scheduled_ghost", "SKIPPED", "already patched")
        tracker.record("disable_link_previews", "SKIPPED", "already patched")
    else:
        m = re.search(
            r"public\s+void\s+sendMessage\s*\(\s*(?:(?:final|@[A-Za-z0-9_]+)\s+)*SendMessageParams\s+(\w+)\s*\)\s*\{",
            txt,
            flags=re.DOTALL,
        )
        if m:
            p = m.group(1)
            pos = m.end()
            txt = (
                txt[:pos]
                + "\n        /* SERGRAM_SEND_HOOK */\n"
                + f"        if ({p} != null && com.sergram.SerGramConfig.shouldSendSilent()) {{ {p}.notify = false; }}\n"
                + f"        if ({p} != null && {p}.scheduleDate == 0 && {p}.peer != 0 && com.sergram.SerGramConfig.shouldSendScheduledGhost()) {{ {p}.scheduleDate = (int) (System.currentTimeMillis() / 1000L) + 12; }}\n"
                + f"        if ({p} != null && com.sergram.SerGramConfig.shouldDisableLinkPreviews()) {{ {p}.searchLinks = false; }}\n"
                + f"        if ({p} != null && {p}.message != null) {{ {p}.message = com.sergram.SerGramConfig.processOutgoingText({p}.message); }}\n"
                + f"        if ({p} != null && {p}.entities != null && {p}.message != null) {{ {p}.entities = com.sergram.SerGramCustomEmoji.encodeOutgoingEntities(currentAccount, {p}.peer, {p}.message, {p}.entities); }}\n"
                + f"        if ({p} != null && {p}.entities != null && {p}.message == null && {p}.caption != null) {{ {p}.entities = com.sergram.SerGramCustomEmoji.encodeOutgoingEntities(currentAccount, {p}.peer, {p}.caption, {p}.entities); }}\n"
                + f"        if ({p} != null && {p}.path != null) {{ com.sergram.SerGramConfig.stripJpegExif({p}.path); }}\n"
                + txt[pos:]
            )
            tracker.record("send_hook", "PATCHED", f"param={p}")
            tracker.record("send_scheduled_ghost", "PATCHED", f"param={p}")
            tracker.record("disable_link_previews", "PATCHED", f"param={p}")
        else:
            tracker.record("send_hook", "MISSED", "sendMessage(SendMessageParams) not matched")
            tracker.record("send_scheduled_ghost", "MISSED", "sendMessage(SendMessageParams) not matched")
            tracker.record("disable_link_previews", "MISSED", "sendMessage(SendMessageParams) not matched")

    if "SERGRAM_CONFIRM_SEND" in txt:
        tracker.record("confirm_sticker", "SKIPPED", "already patched")
    else:
        m_conf = re.search(
            r"public\s+void\s+sendMessage\s*\(\s*(?:(?:final|@[A-Za-z0-9_]+)\s+)*SendMessageParams\s+(\w+)\s*\)\s*\{",
            txt,
            flags=re.DOTALL,
        )
        if m_conf:
            p = m_conf.group(1)
            pos = m_conf.end()
            txt = (
                txt[:pos]
                + "\n        /* SERGRAM_CONFIRM_SEND */\n"
                + f"        if ({p} != null && (com.sergram.SerGramConfig.shouldConfirmSticker() || com.sergram.SerGramConfig.shouldConfirmGif())) {{\n"
                + f"            final SendMessageParams sgRef = {p};\n"
                + "            if (com.sergram.SerGramConfig.maybeConfirmSend(\n"
                + "                com.sergram.SerGramConfig.isStickerSendParams(sgRef.document),\n"
                + "                com.sergram.SerGramConfig.isGifSendParams(sgRef.document),\n"
                + "                () -> sendMessage(sgRef)\n"
                + "            )) { return; }\n"
                + "        }\n"
                + txt[pos:]
            )
            tracker.record("confirm_sticker", "PATCHED", f"sticker+gif param={p}")
        else:
            tracker.record("confirm_sticker", "MISSED", "sendMessage(SendMessageParams) not matched")

    if "SERGRAM_FORWARD_NO_QUOTE" in txt:
        tracker.record("forward_no_quote", "SKIPPED", "already patched")
    else:
        txt, n = re.subn(
            r"(TLRPC\.TL_messages_forwardMessages\s+(\w+)\s*=\s*new\s+TLRPC\.TL_messages_forwardMessages\(\);)",
            lambda m: (
                f"{m.group(1)} if (com.sergram.SerGramConfig.shouldForwardNoQuote()) {{ {m.group(2)}.drop_author = true; }} /* SERGRAM_FORWARD_NO_QUOTE */"
            ),
            txt,
        )
        tracker.record("forward_no_quote", "PATCHED" if n > 0 else "MISSED", f"{n} site(s)" if n else "")

    if "SERGRAM_EDIT_EMOJI_ENCODE" not in txt:
        txt, n_ed = re.subn(
            r"([ \t]*)(if\s*\(\s*entities\s*!=\s*null\s*\)\s*\{\s*\n\s*req\.entities\s*=\s*entities;\s*\n\s*req\.flags\s*\|=\s*8;\s*\n\s*\})",
            r"\g<1>/* SERGRAM_EDIT_EMOJI_ENCODE */\n\g<1>if (entities != null && message != null && messageObject != null) { entities = com.sergram.SerGramCustomEmoji.encodeOutgoingEntities(currentAccount, messageObject.getDialogId(), message, entities); }\n\g<1>\g<2>",
            txt,
            count=1,
        )
        if n_ed > 0:
            log("OK", "SendMessagesHelper editMessage custom emoji encoder wired")

    if txt != orig:
        if not safe_write_java(path, orig, txt, "SendMessagesHelper silent/scheduled send, link previews, EXIF, Clean URLs, calculator, sticker+GIF confirm & no-quote forward"):
            for name in ("send_hook", "send_scheduled_ghost", "disable_link_previews", "confirm_sticker", "forward_no_quote"):
                if tracker.results[name].status == "PATCHED":
                    tracker.record(name, "MISSED", "brace check reverted file")


def patch_browser_clean_urls(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/browser/Browser.java"
    if not path.is_file():
        tracker.record("clean_urls_open", "MISSED", "Browser.java not found")
        tracker.record("external_links_open", "MISSED", "Browser.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig

    clean_status = "SKIPPED" if "SERGRAM_CLEAN_URLS" in txt else "MISSED"
    ext_status = "SKIPPED" if "SERGRAM_EXTERNAL_LINKS" in txt else "MISSED"

    # Prefer the core openUrl overload with allowInAppBrowser (longest signature = implementation body).
    ext_matches = list(re.finditer(
        r"public\s+static\s+void\s+openUrl\s*\(\s*(?:(?:final|@[A-Za-z0-9_]+)\s+)*Context\s+\w+\s*,\s*(?:(?:final|@[A-Za-z0-9_]+)\s+)*Uri\s+(\w+)\s*,[^)]*\bboolean\s+allowInAppBrowser\b[^)]*\)\s*\{",
        txt,
        flags=re.DOTALL,
    ))
    all_matches = list(re.finditer(
        r"public\s+static\s+void\s+openUrl\s*\(\s*(?:(?:final|@[A-Za-z0-9_]+)\s+)*Context\s+\w+\s*,\s*(?:(?:final|@[A-Za-z0-9_]+)\s+)*Uri\s+(\w+)\s*,\s*boolean[^)]*\)\s*\{",
        txt,
        flags=re.DOTALL,
    ))
    m = max(ext_matches, key=lambda mm: len(mm.group(0))) if ext_matches else (all_matches[0] if all_matches else None)

    if m:
        uri_var = m.group(1)
        param_slice = txt[m.start():m.end()]
        inject = ""
        if clean_status == "MISSED":
            if re.search(rf"\bfinal\s+Uri\s+{re.escape(uri_var)}\b", param_slice):
                param_slice = re.sub(rf"\bfinal\s+(Uri\s+{re.escape(uri_var)})\b", r"\1", param_slice)
            inject += f"\n        /* SERGRAM_CLEAN_URLS */\n        if ({uri_var} != null) {{ {uri_var} = com.sergram.SerGramConfig.cleanUrlUri({uri_var}); }}\n"
            clean_status = "PATCHED"
        if ext_status == "MISSED" and re.search(r"\bboolean\s+allowInAppBrowser\b", param_slice):
            if re.search(r"\bfinal\s+boolean\s+allowInAppBrowser\b", param_slice):
                param_slice = re.sub(r"\bfinal\s+(boolean\s+allowInAppBrowser)\b", r"\1", param_slice)
            has_allow_custom = bool(re.search(r"\bboolean\s+_allowCustom\b", param_slice)) and not bool(re.search(r"\bfinal\s+boolean\s+_allowCustom\b", param_slice))
            custom_stmt = " _allowCustom = false;" if has_allow_custom else ""
            inject += f"        /* SERGRAM_EXTERNAL_LINKS */\n        if (com.sergram.SerGramConfig.shouldOpenLinksExternally()) {{ allowInAppBrowser = false;{custom_stmt} }}\n"
            ext_status = "PATCHED"
        if inject:
            txt = txt[:m.start()] + param_slice + inject + txt[m.end():]
            if not safe_write_java(path, orig, txt, "Browser clean tracking URLs & external browser preference"):
                if clean_status == "PATCHED":
                    clean_status = "MISSED"
                if ext_status == "PATCHED":
                    ext_status = "MISSED"
        tracker.record("clean_urls_open", clean_status, f"param={uri_var}" if clean_status == "PATCHED" else ("already patched" if clean_status == "SKIPPED" else "brace check reverted file"))
        tracker.record("external_links_open", ext_status, "allowInAppBrowser=false" if ext_status == "PATCHED" else ("already patched" if ext_status == "SKIPPED" else "allowInAppBrowser param not matched"))
    else:
        tracker.record("clean_urls_open", clean_status, "Browser.openUrl(Context, Uri, boolean...) not matched")
        tracker.record("external_links_open", ext_status, "Browser.openUrl(Context, Uri, boolean...) not matched")


def patch_dialog_cell_lock_preview(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/Cells/DialogCell.java"
    if not path.is_file():
        tracker.record("lock_hide_preview", "MISSED", "DialogCell.java not found")
        tracker.record("hide_online_dot", "MISSED", "DialogCell.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig

    if "SERGRAM_LOCK_PREVIEW" in txt:
        tracker.record("lock_hide_preview", "SKIPPED", "already patched")
    elif "currentDialogId" not in txt or "messageString" not in txt:
        tracker.record("lock_hide_preview", "MISSED", "currentDialogId/messageString fields missing")
    else:
        m_final = re.search(r"([ \t]*)(CharSequence\s+messageStringFinal\s*;)", txt)
        if m_final:
            indent = m_final.group(1)
            inject = (
                f"\n{indent}/* SERGRAM_LOCK_PREVIEW */\n"
                f"{indent}messageString = com.sergram.SerGramConfig.maskLockedPreview(currentDialogId, messageString);\n"
            )
            txt = txt[: m_final.end()] + inject + txt[m_final.end() :]
            tracker.record("lock_hide_preview", "PATCHED", "before messageStringFinal layout")
        else:
            m = re.search(r"([ \t]*)(messageLayout\s*=\s*new\s+StaticLayout\s*\(\s*messageString\b)", txt)
            if not m:
                tracker.record("lock_hide_preview", "MISSED", "messageStringFinal / StaticLayout(messageString) not matched")
            else:
                indent = m.group(1)
                inject = (
                    f"{indent}/* SERGRAM_LOCK_PREVIEW */\n"
                    f"{indent}messageString = com.sergram.SerGramConfig.maskLockedPreview(currentDialogId, messageString);\n"
                )
                txt = txt[: m.start()] + inject + txt[m.start() :]
                tracker.record("lock_hide_preview", "PATCHED", "before StaticLayout(messageString)")

    txt, st_dot = inject_after_method_open(
        txt,
        r"private\s+boolean\s+isOnline\s*\(\s*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldHideOnlineDot()) { return false; }",
        "SERGRAM_HIDE_ONLINE_DOT",
    )
    tracker.record("hide_online_dot", st_dot)

    if txt != orig:
        if not safe_write_java(path, orig, txt, "DialogCell hide locked chat preview & online dot"):
            for name in ("lock_hide_preview", "hide_online_dot"):
                if tracker.results[name].status == "PATCHED":
                    tracker.record(name, "MISSED", "brace check reverted file")


def patch_notifications_lock_hide(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/NotificationsController.java"
    if not path.is_file():
        tracker.record("lock_hide_notif", "MISSED", "NotificationsController.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    if "SERGRAM_LOCK_NOTIF" in orig:
        tracker.record("lock_hide_notif", "SKIPPED", "already patched")
        return
    m = re.search(
        r"(?:private|protected|public)\s+String\s+getStringForMessage\s*\([^)]*MessageObject\s+(\w+)[^)]*\)\s*\{",
        orig,
        flags=re.DOTALL,
    )
    if not m:
        tracker.record("lock_hide_notif", "MISSED", "getStringForMessage(...MessageObject...) not matched")
        return
    mo_var = m.group(1)
    inject = (
        f"\n        /* SERGRAM_LOCK_NOTIF */\n"
        f"        if ({mo_var} != null && com.sergram.SerGramConfig.shouldHideLockedNotif() && com.sergram.SerGramConfig.isChatLocked({mo_var}.getDialogId()) && !com.sergram.SerGramConfig.isChatUnlockedThisSession({mo_var}.getDialogId())) {{ return \"New message in locked chat\"; }}\n"
    )
    txt = orig[:m.end()] + inject + orig[m.end():]
    if safe_write_java(path, orig, txt, "NotificationsController hide locked chat content"):
        tracker.record("lock_hide_notif", "PATCHED", f"param={mo_var}")
    else:
        tracker.record("lock_hide_notif", "MISSED", "brace check reverted file")


def _parse_java_params(param_str: str) -> list[tuple[str, str]]:
    """Splits a Java parameter list into (type_without_final, name) pairs, respecting generics."""
    cleaned = param_str.strip()
    if not cleaned:
        return []
    parts: list[str] = []
    cur: list[str] = []
    angle = 0
    paren = 0
    for ch in cleaned:
        if ch == "<":
            angle += 1
        elif ch == ">":
            angle = max(0, angle - 1)
        elif ch == "(":
            paren += 1
        elif ch == ")":
            paren = max(0, paren - 1)
        if ch == "," and angle == 0 and paren == 0:
            parts.append("".join(cur).strip())
            cur = []
        else:
            cur.append(ch)
    if cur:
        parts.append("".join(cur).strip())
    result: list[tuple[str, str]] = []
    for raw in parts:
        # Remove annotations like @Nullable / @NonNull
        no_ann = re.sub(r"@[A-Za-z0-9_]+(?:\([^)]*\))?\s*", "", raw).strip()
        no_final = re.sub(r"\bfinal\s+", "", no_ann).strip()
        tokens = no_final.rsplit(None, 1)
        if len(tokens) == 2:
            result.append((tokens[0].strip(), tokens[1].strip()))
    return result


def patch_voip_confirm_call(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/Components/voip/VoIPHelper.java"
    if not path.is_file():
        tracker.record("confirm_call", "MISSED", "VoIPHelper.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    if "SERGRAM_CONFIRM_CALL" in orig:
        tracker.record("confirm_call", "SKIPPED", "already patched")
        return
    matches = list(re.finditer(
        r"public\s+static\s+void\s+startCall\s*\(([^)]*Activity\s+\w+[^)]*)\)\s*\{",
        orig,
        flags=re.DOTALL,
    ))
    if not matches:
        tracker.record("confirm_call", "MISSED", "VoIPHelper.startCall(...Activity...) not matched")
        return
    # Pick the core overload with the most parameters so wrappers delegate through one prompt.
    best_match = None
    best_parsed: list[tuple[str, str]] = []
    for cand in matches:
        cand_parsed = _parse_java_params(cand.group(1))
        if len(cand_parsed) > len(best_parsed) and not any("..." in t for t, _ in cand_parsed):
            act_ok = any(t == "Activity" or t.endswith(".Activity") for t, _ in cand_parsed)
            if act_ok:
                best_match = cand
                best_parsed = cand_parsed
    if best_match is None or not best_parsed:
        tracker.record("confirm_call", "MISSED", "could not parse non-varargs startCall parameters")
        return
    m = best_match
    parsed = best_parsed
    act_pair = next(((t, n) for t, n in parsed if t == "Activity" or t.endswith(".Activity")), None)
    if not act_pair:
        tracker.record("confirm_call", "MISSED", "Activity parameter missing")
        return
    act_var = act_pair[1]
    copy_lines = []
    call_args = []
    for idx, (ptype, pname) in enumerate(parsed):
        ref_name = f"sgArg{idx}"
        copy_lines.append(f"            final {ptype} {ref_name} = {pname};")
        call_args.append(ref_name)
    act_ref = f"sgArg{parsed.index(act_pair)}"
    inject = (
        "\n        /* SERGRAM_CONFIRM_CALL */\n"
        f"        if (com.sergram.SerGramConfig.shouldConfirmCall() && {act_var} != null && !com.sergram.SerGramConfig.consumeCallBypass()) {{\n"
        + "\n".join(copy_lines) + "\n"
        + f"            com.sergram.SerGramConfig.showConfirmDialog({act_ref}, \"Start call?\", \"Confirm before placing this call.\", \"Call\", () -> {{\n"
        + "                com.sergram.SerGramConfig.grantCallBypass();\n"
        + f"                startCall({', '.join(call_args)});\n"
        + "            });\n"
        + "            return;\n"
        + "        }\n"
    )
    txt = orig[:m.end()] + inject + orig[m.end():]
    if safe_write_java(path, orig, txt, "VoIPHelper confirm before placing calls"):
        tracker.record("confirm_call", "PATCHED", f"params={len(parsed)}")
    else:
        tracker.record("confirm_call", "MISSED", "brace check reverted file")


def patch_voip_relay(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/voip/VoIPService.java"
    if not path.is_file():
        tracker.record("force_relay", "MISSED", "VoIPService.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    if "SERGRAM_FORCE_RELAY" in orig:
        tracker.record("force_relay", "SKIPPED", "already patched")
        return
    txt = orig
    total_n = 0

    # Modern Telegram-Android: udp_p2p = udp_reflector = true; -> keep reflector true, gate p2p
    txt, n1 = re.subn(
        r"(\b(\w+\.protocol)\.udp_p2p\s*=\s*\2\.udp_reflector\s*=\s*)true\s*;",
        r"\2.udp_reflector = true; \2.udp_p2p = !com.sergram.SerGramConfig.shouldForceCallRelay(); /* SERGRAM_FORCE_RELAY */",
        txt,
    )
    total_n += n1

    # Modern Telegram-Android: standalone udp_p2p = true;
    txt, n2 = re.subn(
        r"(\b\w+\.protocol\.udp_p2p\s*=\s*)true\s*;",
        r"\g<1>!com.sergram.SerGramConfig.shouldForceCallRelay(); /* SERGRAM_FORCE_RELAY */",
        txt,
    )
    total_n += n2

    # Modern Telegram-Android: Instance.Config(..., privateCall.p2p_allowed, ...)
    txt, n3 = re.subn(
        r"(,\s*)(\w+\.p2p_allowed)(\s*,)",
        r"\g<1>(!com.sergram.SerGramConfig.shouldForceCallRelay() && \g<2>)\g<3> /* SERGRAM_FORCE_RELAY */",
        txt,
    )
    total_n += n3

    # Fallback for older Telegram-Android refs using allowP2p / allow_p2p
    if total_n == 0:
        txt, n4 = re.subn(
            r"(\ballowP2p\s*=\s*)([^;]+);",
            r"\g<1>(!com.sergram.SerGramConfig.shouldForceCallRelay() && (\g<2>)); /* SERGRAM_FORCE_RELAY */",
            txt,
            count=1,
        )
        total_n += n4
    if total_n == 0:
        txt, n5 = re.subn(
            r"(\ballow_p2p\s*=\s*)([^;]+);",
            r"\g<1>(!com.sergram.SerGramConfig.shouldForceCallRelay() && (\g<2>)); /* SERGRAM_FORCE_RELAY */",
            txt,
            count=1,
        )
        total_n += n5

    if total_n > 0 and safe_write_java(path, orig, txt, "VoIPService force relay calls"):
        tracker.record("force_relay", "PATCHED", f"{total_n} site(s)")
    else:
        tracker.record("force_relay", "MISSED", "udp_p2p/p2p_allowed/allowP2p not matched")


def patch_hide_stories(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/Stories/StoriesController.java"
    if not path.is_file():
        tracker.record("hide_stories", "MISSED", "StoriesController.java not found")
        tracker.record("hide_story_views", "MISSED", "StoriesController.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt, st = inject_after_method_open(
        orig,
        r"public\s+boolean\s+hasStories\s*\([^)]*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldHideStories()) { return false; }",
        "SERGRAM_HIDE_STORIES",
    )
    txt, st_v1 = inject_after_method_open(
        txt,
        r"public\s+boolean\s+markStoryAsRead\s*\(\s*TL_stories\.PeerStories\s+\w+\s*,\s*TL_stories\.StoryItem\s+\w+\s*,\s*boolean\s+\w+\s*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldHideStoryViews()) { return false; }",
        "SERGRAM_HIDE_STORY_VIEWS_1",
    )
    txt, st_v2 = inject_after_method_open(
        txt,
        r"protected\s+boolean\s+markAsRead\s*\(\s*int\s+\w+\s*\)\s*\{\s*(?=if\s*\(\s*seenStories\.contains)",
        "if (com.sergram.SerGramConfig.shouldHideStoryViews()) { return false; }",
        "SERGRAM_HIDE_STORY_VIEWS_2",
    )
    if txt != orig and not safe_write_java(path, orig, txt, "StoriesController hide stories & anonymous story views"):
        st = "MISSED"
        st_v1 = "MISSED"
        st_v2 = "MISSED"
    tracker.record("hide_stories", st)
    sv_st = "SKIPPED" if (st_v1 == "SKIPPED" and st_v2 == "SKIPPED") else ("PATCHED" if (st_v1 in ("PATCHED", "SKIPPED") or st_v2 in ("PATCHED", "SKIPPED")) else "MISSED")
    tracker.record("hide_story_views", sv_st, f"markStoryAsRead={st_v1}, markAsRead={st_v2}")


def patch_save_any_story(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/Stories/PeerStoriesView.java"
    if not path.is_file():
        tracker.record("save_any_story", "MISSED", "PeerStoriesView.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt, st = inject_after_method_open(
        orig,
        r"public\s+boolean\s+allowScreenshots\s*\(\s*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldSaveAnyStory()) { return true; }",
        "SERGRAM_SAVE_ANY_STORY",
    )
    if txt != orig and not safe_write_java(path, orig, txt, "PeerStoriesView allow saving restricted stories"):
        st = "MISSED"
    tracker.record("save_any_story", st)


def patch_user_config(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/UserConfig.java"
    if not path.is_file():
        tracker.record("local_premium", "MISSED", "UserConfig.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt, st = inject_after_method_open(
        orig,
        r"public\s+boolean\s+isPremium\s*\(\s*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldLocalPremium()) { return true; }",
        "SERGRAM_LOCAL_PREMIUM",
    )
    if txt != orig and not safe_write_java(path, orig, txt, "UserConfig local Premium unlock"):
        st = "MISSED"
    tracker.record("local_premium", st)


def patch_contacts_system_account(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/ContactsController.java"
    if not path.is_file():
        tracker.record("hide_system_account", "MISSED", "ContactsController.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt, st = inject_after_method_open(
        orig,
        r"public\s+void\s+checkAppAccount\s*\(\s*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldHideSystemAccount()) { systemAccount = null; return; }",
        "SERGRAM_HIDE_SYSTEM_ACCOUNT",
    )
    if txt != orig and not safe_write_java(path, orig, txt, "ContactsController hide system account"):
        st = "MISSED"
    tracker.record("hide_system_account", st)


def patch_media_data_controller(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/MediaDataController.java"
    if not path.is_file():
        tracker.record("disable_upload_drafts", "MISSED", "MediaDataController.java not found")
        tracker.record("hide_trending_stickers", "MISSED", "MediaDataController.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig

    if "SERGRAM_DISABLE_UPLOAD_DRAFTS" in txt:
        tracker.record("disable_upload_drafts", "SKIPPED", "already patched")
    else:
        m_draft = re.search(
            r"(TLRPC\.TL_messages_saveDraft\s+req\s*=\s*new\s+TLRPC\.TL_messages_saveDraft\(\);\s*req\.peer\s*=\s*getMessagesController\(\)\.getInputPeer\(dialogId\);\s*if\s*\(req\.peer\s*==\s*null\)\s*\{\s*return;\s*\})",
            txt,
            flags=re.DOTALL,
        )
        if m_draft:
            txt = txt[:m_draft.end()] + "\n                /* SERGRAM_DISABLE_UPLOAD_DRAFTS */\n                if (com.sergram.SerGramConfig.shouldDisableUploadDrafts()) { return; }" + txt[m_draft.end():]
            tracker.record("disable_upload_drafts", "PATCHED")
        else:
            tracker.record("disable_upload_drafts", "MISSED", "TL_messages_saveDraft block not matched")

    txt, st_tr = inject_after_method_open(
        txt,
        r"public\s+void\s+loadFeaturedStickers\s*\(\s*boolean\s+\w+\s*,\s*boolean\s+\w+\s*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldHideTrendingStickers()) { return; }",
        "SERGRAM_HIDE_TRENDING_STICKERS",
    )
    tracker.record("hide_trending_stickers", st_tr)

    if txt != orig and not safe_write_java(path, orig, txt, "MediaDataController local drafts & hide trending stickers"):
        for name in ("disable_upload_drafts", "hide_trending_stickers"):
            if tracker.results[name].status == "PATCHED":
                tracker.record(name, "MISSED", "brace check reverted file")


def patch_chat_message_cell(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java"
    if not path.is_file():
        for name in ("semi_transparent_deleted", "hide_msg_reactions", "compact_edit_label"):
            tracker.record(name, "MISSED", "ChatMessageCell.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig

    # 1) Semi-transparent deleted messages (resets alpha to 1.0f on recycled cells)
    if "SERGRAM_SEMI_TRANSPARENT_DEL" in txt:
        tracker.record("semi_transparent_deleted", "SKIPPED", "already patched")
    else:
        m_set = re.search(
            r"public\s+void\s+setMessageObject\s*\(\s*MessageObject\s+(\w+)\s*,[^)]*boolean\s+lastInChatList\s*\)\s*\{",
            txt,
            flags=re.DOTALL,
        )
        if m_set:
            mo = m_set.group(1)
            inject = (
                "\n        /* SERGRAM_SEMI_TRANSPARENT_DEL */\n"
                f"        if ({mo} != null && com.sergram.SerGramLiveTyping.isLiveDraftMessage({mo}.getDialogId(), {mo}.getId())) {{\n"
                "            setAlpha(0.86f);\n"
                f"        }} else if ({mo} != null && {mo}.messageOwner != null && com.sergram.SerGramConfig.shouldSemiTransparentDeleted()) {{\n"
                f"            boolean sgIsCh = ({mo}.messageOwner.peer_id instanceof TLRPC.TL_peerChannel);\n"
                f"            setAlpha(com.sergram.SerGramConfig.isMessageDeleted({mo}.getDialogId(), {mo}.getId(), sgIsCh) ? 0.58f : 1.0f);\n"
                "        } else {\n"
                "            setAlpha(1.0f);\n"
                "        }\n"
            )
            txt = txt[:m_set.end()] + inject + txt[m_set.end():]
            tracker.record("semi_transparent_deleted", "PATCHED")
        else:
            tracker.record("semi_transparent_deleted", "MISSED", "setMessageObject 6-arg signature not matched")

    # 2) Hide reactions on messages
    if "SERGRAM_HIDE_MSG_REACTIONS" in txt:
        tracker.record("hide_msg_reactions", "SKIPPED", "already patched")
    else:
        txt, n_rx = re.subn(
            r"if\s*\(\s*messageObject\.shouldDrawReactions\(\)\s*&&",
            "if (!com.sergram.SerGramConfig.shouldHideMsgReactions() && messageObject.shouldDrawReactions() && /* SERGRAM_HIDE_MSG_REACTIONS */",
            txt,
            count=1,
        )
        tracker.record("hide_msg_reactions", "PATCHED" if n_rx > 0 else "MISSED")

    # 3) Compact edit label
    if "SERGRAM_COMPACT_EDIT_LABEL" in txt:
        tracker.record("compact_edit_label", "SKIPPED", "already patched")
    else:
        txt, n_ed = re.subn(
            r"return\s+getString\(R\.string\.EditedMessage\)\s*\+\s*\" \"",
            'return (com.sergram.SerGramConfig.shouldCompactEditLabel() ? "✎" : getString(R.string.EditedMessage)) + " " /* SERGRAM_COMPACT_EDIT_LABEL */',
            txt,
            count=1,
        )
        tracker.record("compact_edit_label", "PATCHED" if n_ed > 0 else "MISSED")

    if txt != orig and not safe_write_java(path, orig, txt, "ChatMessageCell deleted alpha, hide reactions & compact edit label"):
        for name in ("semi_transparent_deleted", "hide_msg_reactions", "compact_edit_label"):
            if tracker.results[name].status == "PATCHED":
                tracker.record(name, "MISSED", "brace check reverted file")


def patch_chat_enter_view(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java"
    if not path.is_file():
        tracker.record("chat_input_size_lines", "MISSED", "ChatActivityEnterView.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    if "SERGRAM_INPUT_MAX_LINES" in orig and "SERGRAM_INPUT_TEXT_SIZE" in orig:
        tracker.record("chat_input_size_lines", "SKIPPED", "already patched")
        return
    txt, n1 = re.subn(
        r"messageEditText\.setMaxLines\(6\);",
        "messageEditText.setMaxLines(com.sergram.SerGramConfig.getChatInputMaxLines()); /* SERGRAM_INPUT_MAX_LINES */",
        orig,
        count=1,
    )
    txt, n2 = re.subn(
        r"messageEditText\.setTextSize\(TypedValue\.COMPLEX_UNIT_DIP,\s*18\);",
        "messageEditText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, com.sergram.SerGramConfig.getChatInputTextSize()); /* SERGRAM_INPUT_TEXT_SIZE */",
        txt,
        count=1,
    )
    if (n1 > 0 or n2 > 0) and safe_write_java(path, orig, txt, "ChatActivityEnterView custom input text size & max lines"):
        tracker.record("chat_input_size_lines", "PATCHED", f"maxLines={n1}, textSize={n2}")
    else:
        tracker.record("chat_input_size_lines", "MISSED", f"maxLines={n1}, textSize={n2}")


def patch_android_utilities(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/AndroidUtilities.java"
    if not path.is_file():
        tracker.record("disable_number_rounding", "MISSED", "AndroidUtilities.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt, st = inject_after_method_open(
        orig,
        r"public\s+static\s+String\s+formatWholeNumber\s*\(\s*int\s+(\w+)\s*,\s*int\s+\w+\s*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldDisableNumberRounding()) { return String.format(java.util.Locale.US, \"%,d\", v); }",
        "SERGRAM_DISABLE_ROUNDING",
    )
    # Use matched parameter name safely if not literally named `v`
    if st == "PATCHED":
        m = re.search(r"public\s+static\s+String\s+formatWholeNumber\s*\(\s*int\s+(\w+)\s*,", orig)
        if m and m.group(1) != "v":
            txt = txt.replace('format(java.util.Locale.US, "%,d", v)', f'format(java.util.Locale.US, "%,d", {m.group(1)})')
    if txt != orig and not safe_write_java(path, orig, txt, "AndroidUtilities disable number rounding"):
        st = "MISSED"
    tracker.record("disable_number_rounding", st)


def patch_photo_viewer(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/PhotoViewer.java"
    if not path.is_file():
        tracker.record("disable_volume_play_video", "MISSED", "PhotoViewer.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    if "SERGRAM_DISABLE_VOL_PLAY" in orig:
        tracker.record("disable_volume_play_video", "SKIPPED", "already patched")
        return
    txt, n = re.subn(
        r"if\s*\(\s*!muteVideo\s*&&\s*sendPhotoType\s*!=\s*SELECT_TYPE_AVATAR\s*&&\s*isCurrentVideo\s*&&\s*videoPlayer\s*!=\s*null",
        "if (!com.sergram.SerGramConfig.shouldDisableVolumePlayVideo() && !muteVideo && sendPhotoType != SELECT_TYPE_AVATAR && isCurrentVideo && videoPlayer != null /* SERGRAM_DISABLE_VOL_PLAY */",
        orig,
        count=1,
    )
    if n > 0 and safe_write_java(path, orig, txt, "PhotoViewer disable volume keys playing videos"):
        tracker.record("disable_volume_play_video", "PATCHED")
    else:
        tracker.record("disable_volume_play_video", "MISSED")


def patch_shared_config(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/SharedConfig.java"
    if not path.is_file():
        tracker.record("use_system_emoji", "MISSED", "SharedConfig.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    if "SERGRAM_SYSTEM_EMOJI" in orig:
        tracker.record("use_system_emoji", "SKIPPED", "already patched")
        return
    txt, n = re.subn(
        r'(useSystemEmoji\s*=\s*preferences\.getBoolean\("useSystemEmoji",\s*false\);)',
        r"\g<1> if (com.sergram.SerGramConfig.shouldUseSystemEmoji()) { useSystemEmoji = true; } /* SERGRAM_SYSTEM_EMOJI */",
        orig,
        count=1,
    )
    if n > 0 and safe_write_java(path, orig, txt, "SharedConfig use system emoji"):
        tracker.record("use_system_emoji", "PATCHED")
    else:
        tracker.record("use_system_emoji", "MISSED")


def _wrap_phone_format_calls(src: str, marker: str) -> tuple[str, int]:
    needle = "PhoneFormat.getInstance().format("
    out: list[str] = []
    idx = 0
    count = 0
    while True:
        pos = src.find(needle, idx)
        if pos == -1:
            out.append(src[idx:])
            break
        start_args = pos + len(needle)
        depth = 1
        j = start_args
        in_str = False
        while j < len(src) and depth > 0:
            ch = src[j]
            if in_str:
                if ch == "\\":
                    j += 1
                elif ch == '"':
                    in_str = False
            else:
                if ch == '"':
                    in_str = True
                elif ch == "(":
                    depth += 1
                elif ch == ")":
                    depth -= 1
            j += 1
        if depth != 0:
            out.append(src[idx:start_args])
            idx = start_args
            continue
        call_expr = src[pos:j]
        out.append(src[idx:pos])
        out.append(f"com.sergram.SerGramConfig.formatPhoneIfAllowed({call_expr}) /* {marker} */")
        idx = j
        count += 1
    return "".join(out), count


def patch_hide_phone_ui(tg_root: Path, tracker: HookTracker) -> None:
    patched_files: list[str] = []
    skipped_files: list[str] = []
    for rel, marker in (
        ("TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java", "SERGRAM_HIDE_PHONE_SETTINGS"),
        ("TMessagesProj/src/main/java/org/telegram/ui/Cells/DrawerProfileCell.java", "SERGRAM_HIDE_PHONE_DRAWER"),
    ):
        p = tg_root / rel
        if not p.is_file():
            continue
        orig = p.read_text(encoding="utf-8")
        if marker in orig:
            skipped_files.append(p.name)
            continue
        txt, n = _wrap_phone_format_calls(orig, marker)
        if n > 0 and safe_write_java(p, orig, txt, f"{p.name} hide phone number"):
            patched_files.append(f"{p.name} ({n} site(s))")
    if patched_files:
        tracker.record("hide_phone", "PATCHED", ", ".join(patched_files))
    elif skipped_files:
        tracker.record("hide_phone", "SKIPPED", ", ".join(skipped_files))
    else:
        tracker.record("hide_phone", "MISSED", "no PhoneFormat call matched in SettingsActivity/DrawerProfileCell")


def patch_launch_activity_unlock(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java"
    if not path.is_file():
        tracker.record("launch_unlock_result", "MISSED", "LaunchActivity.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    if "SERGRAM_UNLOCK_RESULT" in orig:
        tracker.record("launch_unlock_result", "SKIPPED", "already patched")
        return
    m = re.search(
        r"protected\s+void\s+onActivityResult\s*\(\s*int\s+(\w+)\s*,\s*int\s+(\w+)\s*,\s*Intent\s+\w+\s*\)\s*\{(?:\s*super\.onActivityResult\([^;]*\);\s*)?",
        orig,
        flags=re.DOTALL,
    )
    if not m:
        tracker.record("launch_unlock_result", "MISSED", "onActivityResult signature not matched")
        return
    req_var, res_var = m.group(1), m.group(2)
    pos = m.end()
    txt = (
        orig[:pos]
        + f"\n        /* SERGRAM_UNLOCK_RESULT */\n"
        + f"        if (com.sergram.SerGramConfig.onActivityUnlockResult({req_var}, {res_var})) {{ return; }}\n"
        + orig[pos:]
    )
    if safe_write_java(path, orig, txt, "LaunchActivity chat unlock result"):
        tracker.record("launch_unlock_result", "PATCHED")
    else:
        tracker.record("launch_unlock_result", "MISSED", "brace check reverted file")


def patch_chat_actions(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java"
    if not path.is_file():
        tracker.record("chat_lock_overlay", "MISSED", "ChatActivity.java not found")
        tracker.record("chat_actions", "MISSED", "ChatActivity.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig

    # Blocking lock overlay inside createView right before returning fragmentView
    if "SERGRAM_CHAT_LOCK_OVERLAY" in txt:
        tracker.record("chat_lock_overlay", "SKIPPED", "already patched")
    else:
        m_ret = re.search(
            r"(public\s+View\s+createView\s*\([^)]*\)\s*\{.*?)(return\s+fragmentView\s*;)",
            txt,
            flags=re.DOTALL,
        )
        if m_ret:
            pos = m_ret.start(2)
            txt = (
                txt[:pos]
                + "/* SERGRAM_CHAT_LOCK_OVERLAY */\n        com.sergram.SerGramConfig.attachLockOverlay(this, dialog_id);\n        "
                + txt[pos:]
            )
            tracker.record("chat_lock_overlay", "PATCHED")
        else:
            tracker.record("chat_lock_overlay", "MISSED", "createView return fragmentView not matched")

    # Quick menu items: support `onItemClick(final int id)` and both `lazilyAddSubItem` & `addSubItem`
    if "SERGRAM_CHAT_ACTIONS_CLICK" in txt and "SERGRAM_CHAT_ACTIONS_MENU" in txt:
        tracker.record("chat_actions", "SKIPPED", "already patched")
    else:
        m_click = re.search(r"public\s+void\s+onItemClick\s*\(\s*(?:final\s+)?int\s+id\s*\)\s*\{", txt)
        m_header_lazy = re.search(r"headerItem\.setContentDescription\([^;]*\);", txt)
        m_header_legacy = re.search(r"headerItem\.addSubItem\([^;]*;", txt)
        use_lazy = bool(m_header_lazy and ("lazilyAddSubItem" in txt))
        m_header = m_header_lazy if use_lazy else m_header_legacy
        if m_click and m_header:
            has_incoming_fields = ("selectedObject" in txt) and ("messages" in txt)
            incoming_click = (
                "\n                if (id == 991014 && getParentActivity() != null && com.sergram.SerGramConfig.isQuickTranslateEnabled()) { "
                "String sgIn = \"\"; "
                "if (selectedObject != null && selectedObject.messageOwner != null && selectedObject.messageOwner.message != null) { sgIn = selectedObject.messageOwner.message; } "
                "else if (messages != null) { for (int sgI = 0; sgI < messages.size(); sgI++) { MessageObject sgM = messages.get(sgI); if (sgM != null && sgM.messageOwner != null && !android.text.TextUtils.isEmpty(sgM.messageOwner.message)) { sgIn = sgM.messageOwner.message; break; } } } "
                "com.sergram.SerGramConfig.openQuickTranslate(getParentActivity(), sgIn); return; }"
                if has_incoming_fields
                else ""
            )
            if use_lazy:
                incoming_menu = (
                    '\n            headerItem.lazilyAddSubItem(991014, R.drawable.msg_translate, "Translate latest message");'
                    if has_incoming_fields
                    else ""
                )
                menu_block = (
                    "\n            /* SERGRAM_CHAT_ACTIONS_MENU */"
                    '\n            headerItem.lazilyAddSubItem(991015, R.drawable.msg_silent, "Toggle Ghost Mode");'
                    '\n            headerItem.lazilyAddSubItem(991016, R.drawable.msg_silent, "Toggle Ghost override (this chat)");'
                    '\n            headerItem.lazilyAddSubItem(991011, R.drawable.msg_info, "Mark chat read (SerGram)");'
                    '\n            headerItem.lazilyAddSubItem(991012, R.drawable.msg_settings, "Lock / Unlock chat");'
                    '\n            headerItem.lazilyAddSubItem(991013, R.drawable.msg_translate, "Quick translate draft");'
                    + incoming_menu
                )
                anchor_pat = r"headerItem\.setContentDescription\([^;]*\);"
            else:
                incoming_menu = (
                    '\n            headerItem.addSubItem(991014, "Translate latest message");'
                    if has_incoming_fields
                    else ""
                )
                menu_block = (
                    "\n            /* SERGRAM_CHAT_ACTIONS_MENU */"
                    '\n            headerItem.addSubItem(991015, "Toggle Ghost Mode");'
                    '\n            headerItem.addSubItem(991016, "Toggle Ghost override (this chat)");'
                    '\n            headerItem.addSubItem(991011, "Mark chat read (SerGram)");'
                    '\n            headerItem.addSubItem(991012, "Lock / Unlock chat");'
                    '\n            headerItem.addSubItem(991013, "Quick translate draft");'
                    + incoming_menu
                )
                anchor_pat = r"headerItem\.addSubItem\([^;]*;"

            candidate = (
                txt[: m_click.end()]
                + "\n                /* SERGRAM_CHAT_ACTIONS_CLICK */\n"
                + "                if (id == 991015) { boolean sgGhostOn = com.sergram.SerGramConfig.toggleGhostMode(); if (avatarContainer != null && (currentUser != null || currentChat != null)) { updateTitle(false); } if (getParentActivity() != null) { android.widget.Toast.makeText(getParentActivity(), sgGhostOn ? \"Ghost Mode ON 👻\" : \"Ghost Mode OFF\", android.widget.Toast.LENGTH_SHORT).show(); } return; }\n"
                + "                if (id == 991016) { boolean sgOvr = com.sergram.SerGramConfig.toggleChatGhostOverride(dialog_id); if (getParentActivity() != null) { android.widget.Toast.makeText(getParentActivity(), sgOvr ? \"Ghost override ON (normal read receipts in this chat)\" : \"Ghost override OFF\", android.widget.Toast.LENGTH_SHORT).show(); } return; }\n"
                + "                if (id == 991011) { com.sergram.SerGramConfig.allowManualReadOnce(dialog_id); getMessagesController().markDialogAsRead(dialog_id, Integer.MAX_VALUE, Integer.MAX_VALUE, 0, false, 0, 0, true, 0); return; }\n"
                + "                if (id == 991012) { boolean sgLocked = com.sergram.SerGramConfig.toggleChatLock(dialog_id); if (getParentActivity() != null) { android.widget.Toast.makeText(getParentActivity(), sgLocked ? \"Chat locked\" : \"Chat unlocked\", android.widget.Toast.LENGTH_SHORT).show(); } return; }\n"
                + "                if (id == 991013 && getParentActivity() != null && com.sergram.SerGramConfig.isQuickTranslateEnabled()) { String sgTxt = chatActivityEnterView != null ? chatActivityEnterView.getFieldText().toString() : \"\"; com.sergram.SerGramConfig.openQuickTranslate(getParentActivity(), sgTxt); return; }"
                + incoming_click
                + txt[m_click.end() :]
            )
            m_header2 = re.search(anchor_pat, candidate)
            if m_header2:
                ins = m_header2.end()
                candidate = candidate[:ins] + menu_block + candidate[ins:]
                txt = candidate
                mode = "lazilyAddSubItem" if use_lazy else "addSubItem"
                detail = f"{mode} + click + override + incoming translate wired" if has_incoming_fields else f"{mode} + click + override wired"
                tracker.record("chat_actions", "PATCHED", detail)
            else:
                tracker.record("chat_actions", "MISSED", "headerItem menu anchor lost after click patch")
        else:
            tracker.record(
                "chat_actions",
                "MISSED",
                f"onItemClick={bool(m_click)}, headerItem={bool(m_header)}",
            )

    # Hide Gift button in ChatActivity
    if "SERGRAM_CHAT_HIDE_GIFT" in txt:
        tracker.record("hide_gift_chat", "SKIPPED", "already patched")
    else:
        txt, n_gc = re.subn(
            r"showGiftButton\s*=\s*chatInfo\s*!=\s*null\s*&&\s*chatInfo\.stargifts_available;",
            "showGiftButton = chatInfo != null && chatInfo.stargifts_available && !com.sergram.SerGramConfig.shouldHideGiftButton(); /* SERGRAM_CHAT_HIDE_GIFT */",
            txt,
        )
        tracker.record("hide_gift_chat", "PATCHED" if n_gc > 0 else "MISSED", f"{n_gc} site(s)" if n_gc else "")

    if txt != orig:
        if not safe_write_java(path, orig, txt, "ChatActivity lock overlay, quick actions & hide gift button"):
            for name in ("chat_lock_overlay", "chat_actions", "hide_gift_chat"):
                if tracker.results[name].status == "PATCHED":
                    tracker.record(name, "MISSED", "brace check reverted file")


def patch_settings_entry(tg_root: Path, tracker: HookTracker) -> None:
    drawable_dir = tg_root / "TMessagesProj/src/main/res/drawable"
    icon_name = (
        "msg_secret"
        if (drawable_dir / "msg_secret.xml").exists() or (drawable_dir / "msg_secret.png").exists()
        else "ic_ab_other"
    )
    active_files: list[str] = []
    did_patch = False

    for path in (
        tg_root / "TMessagesProj/src/main/java/org/telegram/ui/PrivacySettingsActivity.java",
        tg_root / "TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java",
    ):
        if not path.is_file():
            continue
        orig = path.read_text(encoding="utf-8")
        txt = orig
        marker = "SERGRAM_SETTINGS_MENU"
        if marker in txt:
            active_files.append(path.name)
            continue

        m_click = re.search(r"public\s+void\s+onItemClick\s*\(\s*(?:final\s+)?int\s+id\s*\)\s*\{", txt)
        if not m_click:
            continue
        file_icon = icon_name
        if "R.drawable.msg2_secret" in txt:
            file_icon = "msg2_secret"
        elif "R.drawable.ic_ab_other" in txt:
            file_icon = "ic_ab_other"
        txt = (
            txt[: m_click.end()]
            + f"\n                /* {marker} */\n"
            + "                if (id == 991001) { presentFragment(new com.sergram.SerGramSettingsActivity()); return; }"
            + txt[m_click.end() :]
        )
        m_create = re.search(r"(\w+)\s*=\s*(?:actionBar|simpleActionBar)\.createMenu\(\)\s*;", txt)
        if m_create:
            menu_var = m_create.group(1)
            insert_at = m_create.end()
            txt = (
                txt[:insert_at]
                + f'\n        {menu_var}.addItem(991001, org.telegram.messenger.R.drawable.{file_icon}).setContentDescription("SerGram Settings");'
                + txt[insert_at:]
            )
        else:
            m_ab = re.search(
                r"(?m)^(\s*)(\w+)\.setActionBarMenuOnItemClick\s*\(",
                txt,
            )
            if not m_ab:
                continue
            indent, action_bar = m_ab.groups()
            # Avoid declaring ActionBarMenu because Telegram 13.4+ simpleActionBar.createMenu() returns SimpleActionBarMenu.
            txt = (
                txt[: m_ab.start()]
                + f'{indent}{action_bar}.createMenu().addItem(991001, org.telegram.messenger.R.drawable.{file_icon}).setContentDescription("SerGram Settings");\n'
                + txt[m_ab.start() :]
            )

        if "SettingsActivity.java" == path.name and "SERGRAM_SETTINGS_CARD" not in txt:
            m_card = re.search(
                r"([ \t]*)(items\.add\(SettingCell\.Factory\.of\(1,\s*IconBackgroundColors\.BLUE\.top[^;]+;)",
                txt,
            )
            m_uclick = re.search(
                r"private\s+void\s+onClick\s*\(\s*UItem\s+(\w+)\s*,\s*View\s+\w+\s*,\s*int\s+\w+\s*,\s*float\s+\w+\s*,\s*float\s+\w+\s*\)\s*\{",
                txt,
            )
            if m_card and m_uclick:
                indent = m_card.group(1)
                card_block = (
                    f"{indent}/* SERGRAM_SETTINGS_CARD */\n"
                    f'{indent}items.add(SettingCell.Factory.of(991001, IconBackgroundColors.RED.top, IconBackgroundColors.RED.bottom, R.drawable.settings_features, "SerGram Settings", "Your Messaging. Your Rules."));\n'
                    f"{indent}items.add(UItem.asShadow(null));\n"
                )
                txt = txt[: m_card.start()] + card_block + txt[m_card.start() :]
                m_uclick2 = re.search(
                    r"private\s+void\s+onClick\s*\(\s*UItem\s+(\w+)\s*,\s*View\s+\w+\s*,\s*int\s+\w+\s*,\s*float\s+\w+\s*,\s*float\s+\w+\s*\)\s*\{",
                    txt,
                )
                if m_uclick2:
                    item_var = m_uclick2.group(1)
                    click_block = (
                        f"\n        /* SERGRAM_SETTINGS_CARD_CLICK */\n"
                        f"        if ({item_var} != null && {item_var}.id == 991001) {{ presentFragment(new com.sergram.SerGramSettingsActivity()); return; }}\n"
                    )
                    txt = txt[: m_uclick2.end()] + click_block + txt[m_uclick2.end() :]

        if safe_write_java(path, orig, txt, f"{path.name} SerGram Settings menu button"):
            active_files.append(path.name)
            did_patch = True

    if did_patch:
        tracker.record("settings_entry", "PATCHED", ", ".join(active_files), critical=True)
    elif active_files:
        tracker.record("settings_entry", "SKIPPED", ", ".join(active_files), critical=True)
    else:
        tracker.record("settings_entry", "MISSED", "neither PrivacySettingsActivity nor SettingsActivity matched", critical=True)


def patch_chat_message_menu(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java"
    if not path.is_file():
        tracker.record("msg_edit_history_menu", "MISSED", "ChatActivity.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    if "SERGRAM_MSG_MENU_ITEMS" in orig and "SERGRAM_MSG_MENU_CLICK" in orig:
        tracker.record("msg_edit_history_menu", "SKIPPED", "already patched")
        return
    txt = orig

    menu_ok = False
    if "SERGRAM_MSG_MENU_ITEMS" in txt:
        menu_ok = True
    else:
        m_anchor = re.search(
            r"([ \t]*if\s*\(\s*showWelcomeMessageRevertOption\s*\(\s*primaryMessage\s*\)\s*\)\s*\{[^}]*\})",
            txt,
            flags=re.DOTALL,
        )
        if m_anchor:
            pos = m_anchor.end()
            inject = (
                "\n\n        /* SERGRAM_MSG_MENU_ITEMS */\n"
                "        if (message != null && message.messageOwner != null) {\n"
                "            boolean sgIsCh = (message.messageOwner.peer_id instanceof TLRPC.TL_peerChannel);\n"
                "            long sgDid = message.getDialogId();\n"
                "            int sgMid = message.getId();\n"
                '            items.add(0, "Details");\n'
                "            options.add(0, 991032);\n"
                "            icons.add(0, R.drawable.msg_info);\n"
                "            if (com.sergram.SerGramConfig.isMessageDeleted(sgDid, sgMid, sgIsCh)) {\n"
                '                items.add(0, "Deleted message info");\n'
                "                options.add(0, 991031);\n"
                "                icons.add(0, R.drawable.msg_delete);\n"
                "            }\n"
                "            int sgEdits = com.sergram.SerGramConfig.getEditRevisionCount(sgDid, sgMid);\n"
                "            if (sgEdits > 0 || (com.sergram.SerGramConfig.shouldTrackEdits() && message.messageOwner.edit_date != 0)) {\n"
                '                String sgEditLabel = sgEdits > 0 ? ("Edit history (" + sgEdits + ")") : "Edited message info";\n'
                "                items.add(0, sgEditLabel);\n"
                "                options.add(0, 991030);\n"
                "                icons.add(0, R.drawable.msg_edit);\n"
                "            }\n"
                "        }\n"
            )
            txt = txt[:pos] + inject + txt[pos:]
            menu_ok = True

    click_ok = False
    if "SERGRAM_MSG_MENU_CLICK" in txt:
        click_ok = True
    else:
        m_proc = re.search(
            r"(private\s+void\s+processSelectedOption\s*\(\s*(?:final\s+)?int\s+(\w+)\s*\)\s*\{.*?)(switch\s*\(\s*\2\s*\)\s*\{)",
            txt,
            flags=re.DOTALL,
        )
        if m_proc:
            opt_var = m_proc.group(2)
            pos = m_proc.start(3)
            inject = (
                "/* SERGRAM_MSG_MENU_CLICK */\n"
                f"        if ({opt_var} == 991032) {{\n"
                "            if (selectedObject != null && selectedObject.messageOwner != null) {\n"
                "                long sgDid = selectedObject.getDialogId();\n"
                "                int sgMid = selectedObject.getId();\n"
                "                long sgSenderId = selectedObject.getSenderId();\n"
                '                String sgSenderName = "";\n'
                "                if (sgSenderId > 0) {\n"
                "                    TLRPC.User sgU = getMessagesController().getUser(sgSenderId);\n"
                "                    if (sgU != null) { sgSenderName = UserObject.getUserName(sgU); }\n"
                "                } else if (sgSenderId < 0) {\n"
                "                    TLRPC.Chat sgC = getMessagesController().getChat(-sgSenderId);\n"
                "                    if (sgC != null && sgC.title != null) { sgSenderName = sgC.title; }\n"
                "                }\n"
                "                boolean sgIsCh = (selectedObject.messageOwner.peer_id instanceof TLRPC.TL_peerChannel);\n"
                "                String sgPubUser = currentChat != null ? ChatObject.getPublicUsername(currentChat) : null;\n"
                "                com.sergram.SerGramConfig.showMessageDetailsDialog(getParentActivity(), sgDid, sgMid, sgSenderId, sgSenderName, selectedObject.messageOwner, sgIsCh, sgPubUser);\n"
                "            }\n"
                "            return;\n"
                "        }\n"
                f"        if ({opt_var} == 991030) {{\n"
                '            String sgCur = selectedObject.messageOwner != null ? selectedObject.messageOwner.message : "";\n'
                "            int sgEditDate = selectedObject.messageOwner != null ? selectedObject.messageOwner.edit_date : 0;\n"
                "            com.sergram.SerGramConfig.showMessageEditHistoryDialog(getParentActivity(), selectedObject.getDialogId(), selectedObject.getId(), sgCur, sgEditDate);\n"
                "            return;\n"
                "        }\n"
                f"        if ({opt_var} == 991031) {{\n"
                '            String sgCur = selectedObject.messageOwner != null ? selectedObject.messageOwner.message : "";\n'
                "            boolean sgIsCh = selectedObject.messageOwner != null && (selectedObject.messageOwner.peer_id instanceof TLRPC.TL_peerChannel);\n"
                "            com.sergram.SerGramConfig.showDeletedMessageDialog(getParentActivity(), sgCur, sgIsCh, selectedObject.getDialogId(), selectedObject.getId());\n"
                "            return;\n"
                "        }\n        "
            )
            txt = txt[:pos] + inject + txt[pos:]
            click_ok = True

    if menu_ok and click_ok and txt != orig and safe_write_java(path, orig, txt, "ChatActivity message details, edit history & deleted info menu"):
        tracker.record("msg_edit_history_menu", "PATCHED", "fillMessageMenu + processSelectedOption (Details + Edit + Deleted)")
    else:
        tracker.record("msg_edit_history_menu", "MISSED", f"menu={menu_ok}, click={click_ok}")


def patch_ghost_chat_header(tg_root: Path, tracker: HookTracker) -> None:
    avatar_path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/Components/ChatAvatarContainer.java"
    chat_path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java"
    if not avatar_path.is_file():
        tracker.record("ghost_chat_header", "MISSED", "ChatAvatarContainer.java not found")
        return

    orig_av = avatar_path.read_text(encoding="utf-8")
    av_state = "MISSED"
    if "SERGRAM_GHOST_HEADER" in orig_av:
        av_state = "SKIPPED"
    else:
        m = re.search(
            r"public\s+void\s+setTitle\s*\(\s*CharSequence\s+(\w+)\s*,\s*boolean\s+\w+\s*,\s*boolean\s+\w+\s*,\s*boolean\s+\w+\s*,\s*boolean\s+\w+\s*,\s*boolean\s+\w+\s*,\s*TLRPC\.EmojiStatus\s+\w+\s*,\s*boolean\s+\w+\s*\)\s*\{",
            orig_av,
        )
        if m:
            val_var = m.group(1)
            inject = (
                "\n        /* SERGRAM_GHOST_HEADER */\n"
                f"        {val_var} = com.sergram.SerGramConfig.decorateChatTitle({val_var});\n"
            )
            txt_av = orig_av[: m.end()] + inject + orig_av[m.end() :]
            if safe_write_java(avatar_path, orig_av, txt_av, "ChatAvatarContainer Ghost Mode header icon"):
                av_state = "PATCHED"

    # Also refresh chat title on ChatActivity.onResume() so toggling Ghost Mode updates immediately.
    refresh_detail = ""
    if av_state in ("PATCHED", "SKIPPED") and chat_path.is_file():
        orig_ch = chat_path.read_text(encoding="utf-8")
        if "SERGRAM_GHOST_TITLE_REFRESH" in orig_ch:
            refresh_detail = " + onResume refresh"
        else:
            m_res = re.search(
                r"(public\s+void\s+onResume\s*\(\s*\)\s*\{\s*super\.onResume\s*\(\s*\)\s*;)",
                orig_ch,
            )
            if m_res:
                inject_ch = (
                    "\n        /* SERGRAM_GHOST_TITLE_REFRESH */\n"
                    "        if (avatarContainer != null && (currentUser != null || currentChat != null)) {\n"
                    "            updateTitle(false);\n"
                    "        }\n"
                )
                txt_ch = orig_ch[: m_res.end()] + inject_ch + orig_ch[m_res.end() :]
                if safe_write_java(chat_path, orig_ch, txt_ch, "ChatActivity Ghost Mode title refresh"):
                    refresh_detail = " + onResume refresh"

    tracker.record("ghost_chat_header", av_state, f"ChatAvatarContainer.setTitle{refresh_detail}" if av_state != "MISSED" else "setTitle 8-arg signature not matched")


def patch_profile_account_info(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java"
    if not path.is_file():
        tracker.record("profile_account_info", "MISSED", "ProfileActivity.java not found")
        tracker.record("hide_gift_profile", "MISSED", "ProfileActivity.java not found")
        tracker.record("hide_wallet_balance", "MISSED", "ProfileActivity.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig

    if "SERGRAM_PROFILE_ACCOUNT_INFO_ROW" in txt:
        tracker.record("profile_account_info", "SKIPPED", "already patched")
    else:
        hits = {}
        # 1) Field declaration
        m = re.search(r"([ \t]*private\s+int\s+phoneRow\s*;)", txt)
        if m:
            txt = txt[: m.end()] + "\n    private int sergramAccountInfoRow = -1;" + txt[m.end() :]
            hits["field"] = True

        # 2) Reset in updateRowsIds
        m = re.search(r"([ \t]*phoneRow\s*=\s*-1\s*;)", txt)
        if m:
            txt = txt[: m.end()] + "\n        sergramAccountInfoRow = -1;" + txt[m.end() :]
            hits["reset"] = True

        # 3) Assign inside info card right before infoEndRow = rowCount - 1;
        m = re.search(r"([ \t]*)(infoEndRow\s*=\s*rowCount\s*-\s*1\s*;)", txt)
        if m:
            ind = m.group(1)
            inject = (
                f"{ind}/* SERGRAM_PROFILE_ACCOUNT_INFO_ROW */\n"
                f"{ind}if (userId != 0 && com.sergram.SerGramConfig.shouldShowAccountInfo()) {{\n"
                f"{ind}    sergramAccountInfoRow = rowCount++;\n"
                f"{ind}}}\n"
            )
            txt = txt[: m.start()] + inject + txt[m.start() :]
            hits["row"] = True

        # 4) Item view type (reuse VIEW_TYPE_TEXT_DETAIL)
        m = re.search(r"(else\s+if\s*\(\s*position\s*==\s*phoneRow\s*\|\|\s*position\s*==\s*locationRow\b)", txt)
        if m:
            txt = txt[: m.start(1)] + "else if (position == phoneRow || position == sergramAccountInfoRow || position == locationRow" + txt[m.end(1) :]
            hits["viewtype"] = True

        # 5) Bind row in onBindViewHolder (also records user profile snapshot for saved last seen / change history)
        m = re.search(r"(?m)^([ \t]*)\}\s*else\s+if\s*\(\s*position\s*==\s*phoneRow\s*\)\s*\{", txt)
        if m:
            ind = m.group(1)
            inject = (
                f"{ind}}} else if (position == sergramAccountInfoRow) {{\n"
                f"{ind}    TLRPC.User sgUser = getMessagesController().getUser(userId);\n"
                f"{ind}    String sgPhone = (sgUser != null && !TextUtils.isEmpty(sgUser.phone)) ? sgUser.phone : vcardPhone;\n"
                f"{ind}    if (sgUser != null) {{\n"
                f"{ind}        int sgLastSeen = (sgUser.status instanceof TLRPC.TL_userStatusOffline) ? sgUser.status.expires : 0;\n"
                f"{ind}        com.sergram.SerGramConfig.recordUserProfileSnapshot(userId, UserObject.getUserName(sgUser), sgUser.username, sgPhone, sgLastSeen);\n"
                f"{ind}    }}\n"
                f"{ind}    String sgMain = com.sergram.SerGramConfig.formatProfileInfoTitle(userId);\n"
                f"{ind}    String sgSub = com.sergram.SerGramConfig.formatProfileInfoSubtitle(userId, sgPhone);\n"
                f"{ind}    detailCell.setTextAndValue(sgMain, sgSub, false);\n"
            )
            pos = m.start()
            txt = txt[:pos] + inject + txt[pos + len(ind) :]
            hits["bind"] = True

        # 6) Handle tap in processOnClickOrPress
        m = re.search(r"(?m)^([ \t]*)\}\s*else\s+if\s*\(\s*position\s*==\s*phoneRow\s*\|\|\s*position\s*==\s*numberRow\s*\)\s*\{", txt)
        if m:
            ind = m.group(1)
            inject = (
                f"{ind}}} else if (position == sergramAccountInfoRow) {{\n"
                f"{ind}    if (getParentActivity() != null) {{\n"
                f"{ind}        TLRPC.User sgUser = getMessagesController().getUser(userId);\n"
                f"{ind}        String sgPhone = (sgUser != null && !TextUtils.isEmpty(sgUser.phone)) ? sgUser.phone : vcardPhone;\n"
                f"{ind}        com.sergram.SerGramConfig.showAccountInfoDialog(getParentActivity(), userId, sgPhone);\n"
                f"{ind}    }}\n"
                f"{ind}    return true;\n"
            )
            pos = m.start()
            txt = txt[:pos] + inject + txt[pos + len(ind) :]
            hits["click"] = True

        required = ("field", "reset", "row", "viewtype", "bind", "click")
        if all(hits.get(k) for k in required):
            tracker.record("profile_account_info", "PATCHED", "all 6 sites + snapshot wired")
        else:
            missing = [k for k in required if not hits.get(k)]
            tracker.record("profile_account_info", "MISSED", f"missing={missing}")

    # Hide Gift button in ProfileActivity
    if "SERGRAM_HIDE_GIFT_PROFILE" in txt:
        tracker.record("hide_gift_profile", "SKIPPED", "already patched")
    else:
        txt, ng1 = re.subn(
            r"boolean\s+gift\s*=\s*!BuildVars\.IS_BILLING_UNAVAILABLE\s*&&\s*!getMessagesController\(\)\.premiumPurchaseBlocked\(\)\s*&&\s*chatInfo\s*!=\s*null\s*&&\s*chatInfo\.stargifts_available;",
            "boolean gift = !BuildVars.IS_BILLING_UNAVAILABLE && !getMessagesController().premiumPurchaseBlocked() && !com.sergram.SerGramConfig.shouldHideGiftButton() && chatInfo != null && chatInfo.stargifts_available; /* SERGRAM_HIDE_GIFT_PROFILE */",
            txt,
        )
        txt, ng2 = re.subn(
            r"if\s*\(\s*!BuildVars\.IS_BILLING_UNAVAILABLE\s*&&\s*!getMessagesController\(\)\.premiumPurchaseBlocked\(\)\s*\)",
            "if (!BuildVars.IS_BILLING_UNAVAILABLE && !getMessagesController().premiumPurchaseBlocked() && !com.sergram.SerGramConfig.shouldHideGiftButton()) /* SERGRAM_HIDE_GIFT_PROFILE */",
            txt,
            count=1,
        )
        tracker.record("hide_gift_profile", "PATCHED" if (ng1 + ng2) > 0 else "MISSED", f"chat={ng1}, user={ng2}")

    # Hide Stars & TON wallet balance rows
    if "SERGRAM_HIDE_WALLET_BAL" in txt:
        tracker.record("hide_wallet_balance", "SKIPPED", "already patched")
    else:
        txt, nw1 = re.subn(
            r"if\s*\(\s*getMessagesController\(\)\.starsPurchaseAvailable\(\)\s*\)\s*\{\s*starsRow\s*=\s*rowCount\+\+;\s*\}",
            "if (!com.sergram.SerGramConfig.shouldHideWalletBalance() && getMessagesController().starsPurchaseAvailable()) { /* SERGRAM_HIDE_WALLET_BAL */ starsRow = rowCount++; }",
            txt,
            count=1,
        )
        txt, nw2 = re.subn(
            r"([ \t]*)(tonRow\s*=\s*rowCount\+\+;)",
            r"\g<1>if (!com.sergram.SerGramConfig.shouldHideWalletBalance()) { \g<2> } /* SERGRAM_HIDE_WALLET_BAL */",
            txt,
            count=1,
        )
        tracker.record("hide_wallet_balance", "PATCHED" if (nw1 + nw2) > 0 else "MISSED", f"stars={nw1}, ton={nw2}")

    if txt != orig:
        if not safe_write_java(path, orig, txt, "ProfileActivity account info, hide gift & wallet balance"):
            for name in ("profile_account_info", "hide_gift_profile", "hide_wallet_balance"):
                if tracker.results[name].status == "PATCHED":
                    tracker.record(name, "MISSED", "brace check reverted file")


def patch_dialogs_activity(tg_root: Path, tracker: HookTracker) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java"
    if not path.is_file():
        tracker.record("home_title_sergram", "MISSED", "DialogsActivity.java not found")
        tracker.record("ghost_quick_toggle", "MISSED", "DialogsActivity.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig

    # 1) Replace Telegram logo ImageSpan with crisp "SerGram" title text
    if "SERGRAM_HOME_TITLE" in txt:
        tracker.record("home_title_sergram", "SKIPPED", "already patched")
    else:
        m_logo = re.search(
            r"([ \t]*)logoDrawable\s*=\s*context\.getResources\(\)\.getDrawable\(R\.drawable\.telegram_logo_2\)\.mutate\(\);.*?actionBar\.setTitle\(ssb,\s*statusDrawable\);",
            txt,
            flags=re.DOTALL,
        )
        if m_logo:
            ind = m_logo.group(1)
            repl = (
                f"{ind}/* SERGRAM_HOME_TITLE */\n"
                f'{ind}SpannableStringBuilder ssb = new SpannableStringBuilder("SerGram");\n'
                f"{ind}actionBar.setTitle(ssb, statusDrawable);"
            )
            txt = txt[: m_logo.start()] + repl + txt[m_logo.end() :]
            tracker.record("home_title_sergram", "PATCHED", "replaced telegram_logo_2 ImageSpan with SerGram")
        else:
            tracker.record("home_title_sergram", "MISSED", "telegram_logo_2 block not matched")

    # 2) Quick Ghost Mode toggle button in top action bar menu
    if (
        "SERGRAM_GHOST_TOGGLE_MENU" in txt
        and "SERGRAM_GHOST_TOGGLE_CLICK" in txt
        and "SERGRAM_GHOST_TOGGLE_RESUME" in txt
    ):
        tracker.record("ghost_quick_toggle", "SKIPPED", "already patched")
    else:
        hits = {}
        m_field = re.search(r"([ \t]*public\s+ActionBarMenuItem\s+searchItem\s*;)", txt)
        if m_field:
            txt = txt[: m_field.end()] + "\n    private ActionBarMenuItem sgGhostMenuItem;" + txt[m_field.end() :]
            hits["field"] = True

        m_menu = re.search(r"([ \t]*ActionBarMenu\s+menu\s*=\s*actionBar\.createMenu\(\)\s*;)", txt)
        if m_menu:
            ind = re.match(r"[ \t]*", m_menu.group(1)).group(0)
            inject = (
                f"\n{ind}/* SERGRAM_GHOST_TOGGLE_MENU */"
                f"\n{ind}sgGhostMenuItem = menu.addItem(991040, org.telegram.messenger.R.drawable.msg_silent);"
                f"\n{ind}com.sergram.SerGramConfig.updateGhostMenuItem(sgGhostMenuItem);"
            )
            txt = txt[: m_menu.end()] + inject + txt[m_menu.end() :]
            hits["menu"] = True

        m_click = re.search(
            r"(actionBar\.setActionBarMenuOnItemClick\s*\(\s*new\s+ActionBar\.ActionBarMenuOnItemClick\s*\(\s*\)\s*\{\s*@Override\s*public\s+void\s+onItemClick\s*\(\s*(?:final\s+)?int\s+id\s*\)\s*\{)",
            txt,
            flags=re.DOTALL,
        )
        if m_click:
            inject = (
                "\n                /* SERGRAM_GHOST_TOGGLE_CLICK */\n"
                "                if (id == 991040) {\n"
                "                    boolean sgGhostOn = com.sergram.SerGramConfig.toggleGhostMode();\n"
                "                    com.sergram.SerGramConfig.updateGhostMenuItem(sgGhostMenuItem);\n"
                "                    if (getParentActivity() != null) {\n"
                '                        android.widget.Toast.makeText(getParentActivity(), sgGhostOn ? "Ghost Mode ON 👻" : "Ghost Mode OFF", android.widget.Toast.LENGTH_SHORT).show();\n'
                "                    }\n"
                "                    return;\n"
                "                }\n"
            )
            txt = txt[: m_click.end()] + inject + txt[m_click.end() :]
            hits["click"] = True

        m_res = re.search(
            r"(public\s+void\s+onResume\s*\(\s*\)\s*\{\s*super\.onResume\s*\(\s*\)\s*;)",
            txt,
        )
        if m_res:
            inject = (
                "\n        /* SERGRAM_GHOST_TOGGLE_RESUME */\n"
                "        com.sergram.SerGramConfig.updateGhostMenuItem(sgGhostMenuItem);"
            )
            txt = txt[: m_res.end()] + inject + txt[m_res.end() :]
            hits["resume"] = True

        req = ("field", "menu", "click", "resume")
        if all(hits.get(k) for k in req):
            tracker.record("ghost_quick_toggle", "PATCHED", "field + menu + click + onResume wired")
        else:
            missing = [k for k in req if not hits.get(k)]
            tracker.record("ghost_quick_toggle", "MISSED", f"missing={missing}")

    if txt != orig:
        if not safe_write_java(path, orig, txt, "DialogsActivity SerGram title & quick Ghost Mode toggle"):
            for name in ("home_title_sergram", "ghost_quick_toggle"):
                if tracker.results[name].status == "PATCHED":
                    tracker.record(name, "MISSED", "brace check reverted file")


def patch_live_typing(tg_root: Path, tracker: HookTracker) -> None:
    """Wire native MTProto Live Typing (messages.setTyping + sendMessageTextDraftAction + updateUserTyping)."""
    nc_path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/NotificationCenter.java"
    mc_path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java"
    ce_path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java"
    ca_path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java"

    missing = [p.name for p in (nc_path, mc_path, ce_path, ca_path) if not p.is_file()]
    if missing:
        tracker.record("live_typing_mtproto", "MISSED", f"missing files: {', '.join(missing)}")
        return

    # 1) NotificationCenter.java: add sergramLiveTypingUpdate & sergramLiveTypingDelete
    nc_orig = nc_path.read_text(encoding="utf-8", errors="replace")
    nc_txt = nc_orig
    if "sergramLiveTypingUpdate" in nc_txt:
        nc_status = "SKIPPED"
    else:
        nc_txt, n_nc = re.subn(
            r"([ \t]*public static final int botForumDraftDelete\s*=\s*totalEvents\+\+;)",
            r"\g<1>\n    public static final int sergramLiveTypingUpdate = totalEvents++; /* SERGRAM_LIVE_TYPING */\n    public static final int sergramLiveTypingDelete = totalEvents++;",
            nc_txt,
            count=1,
        )
        nc_status = "PATCHED" if n_nc > 0 and safe_write_java(nc_path, nc_orig, nc_txt, "NotificationCenter Live Typing events") else "MISSED"

    # 2) MessagesController.java: intercept TL_sendMessageTextDraftAction for 1-on-1 user chats
    mc_orig = mc_path.read_text(encoding="utf-8", errors="replace")
    mc_txt = mc_orig
    if "SERGRAM_LIVE_TYPING_RX" in mc_txt:
        mc_status = "SKIPPED"
    else:
        mc_txt, n_mc = re.subn(
            r"([ \t]*)(if\s*\(\s*action\s+instanceof\s+TLRPC\.TL_sendMessageTextDraftAction\s*\)\s*\{)",
            r"\g<1>/* SERGRAM_LIVE_TYPING_RX */\n"
            r"\g<1>if (chatId == 0 && action instanceof TLRPC.TL_sendMessageTextDraftAction && com.sergram.SerGramLiveTyping.onIncomingDraftUpdate(currentAccount, userId, threadId, (TLRPC.TL_sendMessageTextDraftAction) action)) { continue; }\n"
            r"\g<1>\g<2>",
            mc_txt,
            count=1,
        )
        mc_status = "PATCHED" if n_mc > 0 and safe_write_java(mc_path, mc_orig, mc_txt, "MessagesController Live Typing receiver") else "MISSED"

    # 3) ChatActivityEnterView.java: send debounced/rate-limited text draft updates on every change
    ce_orig = ce_path.read_text(encoding="utf-8", errors="replace")
    ce_txt = ce_orig
    if "SERGRAM_LIVE_TYPING_TX" in ce_txt:
        ce_status = "SKIPPED"
    else:
        ce_txt, n_ce = re.subn(
            r"(if\s*\(\s*prevText\s*!=\s*null\s*\)\s*\{\s*\n\s*ignorePrevTextChange\s*=\s*true;\s*\n\s*editable\.replace\(0,\s*editable\.length\(\),\s*prevText\);\s*\n\s*prevText\s*=\s*null;\s*\n\s*ignorePrevTextChange\s*=\s*false;\s*\n\s*return;\s*\n\s*\})",
            r"\g<1>\n                /* SERGRAM_LIVE_TYPING_TX */\n                if (!ignoreTextChange && (innerTextChange == 0 || innerTextChange == 2) && !ignorePrevTextChange) {\n"
            + r'                    com.sergram.SerGramLiveTyping.onComposerTextChanged(currentAccount, dialog_id, (int) getThreadMessageId(), editable != null ? editable.toString() : "", editingMessageObject != null, isInScheduleMode());'
            + r"\n                }",
            ce_txt,
            count=1,
        )
        ce_status = "PATCHED" if n_ce > 0 and safe_write_java(ce_path, ce_orig, ce_txt, "ChatActivityEnterView Live Typing sender") else "MISSED"

    # 4) ChatActivity.java: register observers, render/replace/delete live bubble, clear on send/leave/receive
    ca_orig = ca_path.read_text(encoding="utf-8", errors="replace")
    ca_txt = ca_orig
    if "SERGRAM_LIVE_TYPING_HANDLER" in ca_txt:
        ca_status = "SKIPPED"
    else:
        ca_txt, n_reg = re.subn(
            r"([ \t]*\.add\(NotificationCenter\.botForumDraftDelete\))",
            r"\g<1>\n            .add(NotificationCenter.sergramLiveTypingUpdate) /* SERGRAM_LIVE_TYPING_REG */\n            .add(NotificationCenter.sergramLiveTypingDelete)",
            ca_txt,
            count=1,
        )
        ca_txt, n_hdl = re.subn(
            r"([ \t]*\})\s*else\s+if\s*\(\s*id\s*==\s*NotificationCenter\.botForumDraftUpdate\s*\)\s*\{",
            r"\g<1> else if (id == NotificationCenter.sergramLiveTypingUpdate) {\n"
            r"            /* SERGRAM_LIVE_TYPING_HANDLER */\n"
            r"            final com.sergram.SerGramLiveTyping.DraftUpdateEvent sgArg = (com.sergram.SerGramLiveTyping.DraftUpdateEvent) args[0];\n"
            r"            if (dialog_id != sgArg.userId || getTopicId() != sgArg.topicId || chatAdapter == null) return;\n"
            r"            if (!com.sergram.SerGramConfig.isLiveTypingEnabled()) return;\n"
            r"            saveScrollPosition2();\n"
            r"            final ArrayList<MessageObject> sgArr = new ArrayList<>(1);\n"
            r"            sgArr.add(sgArg.messageObject);\n"
            r"            replaceMessageObjects(sgArr, 0, true, true);\n"
            r"            if (!sgArr.isEmpty()) {\n"
            r"                processNewMessages(sgArr);\n"
            r"            }\n"
            r"        } else if (id == NotificationCenter.sergramLiveTypingDelete) {\n"
            r"            final com.sergram.SerGramLiveTyping.DraftDeleteEvent sgArg = (com.sergram.SerGramLiveTyping.DraftDeleteEvent) args[0];\n"
            r"            if (dialog_id != sgArg.userId || getTopicId() != sgArg.topicId) return;\n"
            r"            final ArrayList<Integer> sgDelArr = new ArrayList<>(1);\n"
            r"            sgDelArr.add(sgArg.localMessageId);\n"
            r"            processDeletedMessages(sgDelArr, 0, false, false);\n"
            r"        } else if (id == NotificationCenter.botForumDraftUpdate) {",
            ca_txt,
            count=1,
        )
        ca_txt, n_rx = re.subn(
            r"([ \t]*)(invalidatePaidMessagesPriceOnIncoming\(arr\);)",
            r"\g<1>com.sergram.SerGramLiveTyping.onIncomingMessagesReceived(currentAccount, dialog_id, (int) getTopicId(), arr); /* SERGRAM_LIVE_TYPING_CLEAR_ON_MSG */\n\g<1>\g<2>",
            ca_txt,
            count=1,
        )
        ca_txt, n_snd = re.subn(
            r"(public\s+void\s+onMessageSend\s*\([^)]*\)\s*\{)",
            r"\g<1>\n            com.sergram.SerGramLiveTyping.clearOutgoingDraft(currentAccount, dialog_id, (int) getTopicId(), true); /* SERGRAM_LIVE_TYPING_CLEAR_SEND */",
            ca_txt,
            count=1,
        )
        ca_txt, n_pau = re.subn(
            r"(@Override\s*\n\s*public\s+void\s+onPause\s*\(\s*\)\s*\{)",
            r"\g<1>\n        com.sergram.SerGramLiveTyping.onChatPaused(currentAccount, dialog_id, (int) getTopicId()); /* SERGRAM_LIVE_TYPING_CLEAR_PAUSE */",
            ca_txt,
            count=1,
        )
        ca_txt, n_des = re.subn(
            r"(@Override\s*\n\s*public\s+void\s+onFragmentDestroy\s*\(\s*\)\s*\{)",
            r"\g<1>\n        com.sergram.SerGramLiveTyping.onChatPaused(currentAccount, dialog_id, (int) getTopicId()); /* SERGRAM_LIVE_TYPING_CLEAR_DESTROY */",
            ca_txt,
            count=1,
        )
        ca_txt, n_res = re.subn(
            r"(@Override\s*\n\s*public\s+void\s+onResume\s*\(\s*\)\s*\{\s*\n\s*super\.onResume\(\);)",
            r"\g<1>\n        /* SERGRAM_LIVE_TYPING_RESUME */\n        { MessageObject sgLtDraft = com.sergram.SerGramLiveTyping.onChatResumed(currentAccount, dialog_id, (int) getTopicId()); if (sgLtDraft != null && chatAdapter != null) { ArrayList<MessageObject> sgLtArr = new ArrayList<>(1); sgLtArr.add(sgLtDraft); replaceMessageObjects(sgLtArr, 0, true, true); if (!sgLtArr.isEmpty()) { processNewMessages(sgLtArr); } } }",
            ca_txt,
            count=1,
        )
        ca_txt, n_conn = re.subn(
            r"(else if\s*\(\s*id\s*==\s*NotificationCenter\.didUpdateConnectionState\s*\)\s*\{\s*\n[ \t]*int\s+state\s*=\s*ConnectionsManager\.getInstance\(account\)\.getConnectionState\(\);)",
            r"\g<1>\n            com.sergram.SerGramLiveTyping.onConnectionStateChanged(currentAccount, state); /* SERGRAM_LIVE_TYPING_CONN */",
            ca_txt,
            count=1,
        )
        ok_ca = all(x > 0 for x in (n_reg, n_hdl, n_rx, n_snd, n_pau, n_des, n_res, n_conn))
        if ok_ca and safe_write_java(ca_path, ca_orig, ca_txt, "ChatActivity Live Typing bubble & lifecycle"):
            ca_status = "PATCHED"
        else:
            ca_status = f"MISSED(reg={n_reg},hdl={n_hdl},rx={n_rx},snd={n_snd},pau={n_pau},des={n_des},res={n_res},conn={n_conn})"

    statuses = [nc_status, mc_status, ce_status, ca_status]
    if all(s == "SKIPPED" for s in statuses):
        tracker.record("live_typing_mtproto", "SKIPPED", "already patched")
    elif all(s in ("PATCHED", "SKIPPED") for s in statuses):
        tracker.record("live_typing_mtproto", "PATCHED", f"nc={nc_status}, mc={mc_status}, ce={ce_status}, ca={ca_status}")
    else:
        tracker.record("live_typing_mtproto", "MISSED", f"nc={nc_status}, mc={mc_status}, ce={ce_status}, ca={ca_status}")


def patch_custom_emoji(tg_root: Path, tracker: HookTracker) -> None:
    """Decode incoming tg://emoji?id= links & harvest Custom Emoji entities in MessageObject."""
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/MessageObject.java"
    if not path.is_file():
        tracker.record("local_custom_emoji", "MISSED", "MessageObject.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig
    if "SERGRAM_CUSTOM_EMOJI_DECODE" in txt and "SERGRAM_CUSTOM_EMOJI_ADDENT" in txt:
        tracker.record("local_custom_emoji", "SKIPPED", "already patched")
        return
    n_c1 = 0
    n_c2 = 0
    n_add = 0
    if "SERGRAM_CUSTOM_EMOJI_DECODE" not in txt:
        txt, n_c1 = re.subn(
            r"(messageOwner\s*=\s*message;\s*\n[ \t]*replyMessageObject\s*=\s*replyToMessage;)",
            r"messageOwner = message;\n        com.sergram.SerGramCustomEmoji.decodeIncomingEntities(messageOwner); /* SERGRAM_CUSTOM_EMOJI_DECODE */\n        replyMessageObject = replyToMessage;",
            txt,
            count=1,
        )
        txt, n_c2 = re.subn(
            r"(messageText\s*=\s*formattedMessage;\s*\n[ \t]*messageOwner\s*=\s*message;)",
            r"\g<1>\n        com.sergram.SerGramCustomEmoji.decodeIncomingEntities(messageOwner); /* SERGRAM_CUSTOM_EMOJI_DECODE_2 */",
            txt,
            count=1,
        )
    if "SERGRAM_CUSTOM_EMOJI_ADDENT" not in txt:
        txt, n_add = re.subn(
            r"(public\s+static\s+boolean\s+addEntitiesToText\s*\(\s*CharSequence\s+text\s*,\s*ArrayList<TLRPC\.MessageEntity>\s+entities\s*,[^)]*int\s+allowed\s*\)\s*\{\s*\n\s*if\s*\(\s*!\(text\s+instanceof\s+Spannable\)\s*\)\s*\{\s*\n\s*return\s+false;\s*\n\s*\})",
            r"\g<1>\n        com.sergram.SerGramCustomEmoji.decodeEntityList(text, entities); /* SERGRAM_CUSTOM_EMOJI_ADDENT */",
            txt,
            count=1,
        )
    if (n_c1 > 0 or n_add > 0) and safe_write_java(path, orig, txt, "MessageObject local custom emoji decoder"):
        tracker.record("local_custom_emoji", "PATCHED", f"ctor1={n_c1}, ctor2={n_c2}, addEntities={n_add}")
    else:
        tracker.record("local_custom_emoji", "MISSED", f"ctor1={n_c1}, ctor2={n_c2}, addEntities={n_add}")


def patch_profile_customization(tg_root: Path, tracker: HookTracker) -> None:
    """Apply read-only account-scoped local/shared profile gradients, name tint & sgp1 bio parsing in ProfileActivity."""
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java"
    if not path.is_file():
        tracker.record("profile_customization", "MISSED", "ProfileActivity.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig
    if "SERGRAM_PROFILE_STYLE" in txt:
        tracker.record("profile_customization", "SKIPPED", "already patched")
        return
    # 1) TopView gradient override (never mutates currentUser / TLRPC.User)
    txt, n_bg = re.subn(
        r"(public void setBackgroundColorId\(MessagesController\.PeerColor peerColor,\s*boolean animated\)\s*\{\s*\n[ \t]*)(if\s*\(\s*peerColor\s*!=\s*null\s*\)\s*\{)",
        r"\g<1>/* SERGRAM_PROFILE_STYLE */\n"
        r"            long sgAcctId = UserConfig.getInstance(currentAccount).getClientUserId();\n"
        r"            com.sergram.SerGramProfileCustomization.ProfileStyle sgProfStyle = (userId != 0) ? com.sergram.SerGramProfileCustomization.getEffectiveStyle(sgAcctId, userId) : null;\n"
        r"            if (sgProfStyle != null) {\n"
        r"                hasColorById = true;\n"
        r"                color1 = sgProfStyle.bgStartColor;\n"
        r"                color2 = sgProfStyle.bgEndColor;\n"
        r"                actionBarBackgroundColor = ColorUtils.blendARGB(color1, color2, 0.25f);\n"
        r"                emojiColor = sgProfStyle.accentColor;\n"
        r"                btnColor = Theme.multAlpha(sgProfStyle.accentColor, .35f);\n"
        r"            } else \g<2>",
        txt,
        count=1,
    )
    # 2) Extract shared sgp1: tag from userInfo.about safely (read-only)
    txt, n_bio = re.subn(
        r"([ \t]*)(if\s*\(\s*userInfo\s*!=\s*null\s*&&\s*!TextUtils\.isEmpty\(userInfo\.about\)\s*\)\s*\{\s*\n[ \t]*userInfoRow\s*=\s*rowCount\+\+;)",
        r"\g<1>\g<2>\n\g<1>    com.sergram.SerGramProfileCustomization.extractAndCacheFromBio(userId, userInfo.about); /* SERGRAM_PROFILE_BIO_PARSE */",
        txt,
        count=1,
    )
    # 3) Apply optional local name tint color on profile title (account-scoped)
    txt, n_name = re.subn(
        r"([ \t]*)(nameTextView\.setTextColor\(peerColor\s*!=\s*null\s*\?\s*Color\.WHITE\s*:\s*ColorUtils\.blendARGB\(getThemedColor\(Theme\.key_profile_title\),\s*Color\.WHITE,\s*currentExpandAnimatorValue\)\);)",
        r"\g<1>long sgNtAcct = UserConfig.getInstance(currentAccount).getClientUserId();\n"
        r"\g<1>com.sergram.SerGramProfileCustomization.ProfileStyle sgNtStyle = (userId != 0) ? com.sergram.SerGramProfileCustomization.getEffectiveStyle(sgNtAcct, userId) : null;\n"
        r"\g<1>if (sgNtStyle != null) { nameTextView.setTextColor(sgNtStyle.nameColor); } else { \g<2> }",
        txt,
        count=1,
    )
    if (n_bg > 0 and n_bio > 0 and n_name > 0) and safe_write_java(path, orig, txt, "ProfileActivity local & shared profile customization"):
        tracker.record("profile_customization", "PATCHED", f"bg={n_bg}, bio={n_bio}, name={n_name}")
    else:
        tracker.record("profile_customization", "MISSED", f"bg={n_bg}, bio={n_bio}, name={n_name}")


def generate_build_features(tg_root: Path, tracker: HookTracker) -> None:
    has_hide_read = tracker.is_active("hide_read")
    has_hide_typing = tracker.is_active("hide_typing")
    has_hide_online = tracker.is_active("hide_online")
    has_send_hook = tracker.is_active("send_hook")
    has_anti_delete = tracker.is_active("anti_delete_private") or tracker.is_active("anti_delete_channel")
    has_msg_text_hook = tracker.is_active("msg_text_hook")
    has_track_edits = tracker.is_active("track_edits_private") or tracker.is_active("track_edits_channel")
    has_forward_no_quote = tracker.is_active("forward_no_quote")
    has_hide_phone = tracker.is_active("hide_phone")
    has_force_relay = tracker.is_active("force_relay")
    has_allow_screenshots = tracker.is_active("allow_screenshots")
    has_bypass_noforwards = tracker.is_active("bypass_noforwards_chat") or tracker.is_active("bypass_noforwards_msg")
    has_block_ads = tracker.is_active("block_ads")
    has_hide_premium = tracker.is_active("hide_premium")
    has_hide_stories = tracker.is_active("hide_stories")
    has_chat_actions = tracker.is_active("chat_actions")
    has_chat_lock = tracker.is_active("chat_lock_overlay") and tracker.is_active("launch_unlock_result")
    has_clean_urls_open = tracker.is_active("clean_urls_open")
    has_external_links = tracker.is_active("external_links_open")
    has_lock_preview = tracker.is_active("lock_hide_preview")
    has_lock_notif = tracker.is_active("lock_hide_notif")
    has_confirm_call = tracker.is_active("confirm_call")
    has_confirm_sticker = tracker.is_active("confirm_sticker")
    has_msg_edit_history_menu = tracker.is_active("msg_edit_history_menu")
    has_ghost_chat_header = tracker.is_active("ghost_chat_header")
    has_profile_account_info = tracker.is_active("profile_account_info")
    has_home_title_sergram = tracker.is_active("home_title_sergram")
    has_ghost_quick_toggle = tracker.is_active("ghost_quick_toggle")

    flags = [
        ("HAS_HIDE_READ", has_hide_read),
        ("HAS_HIDE_PLAYED_MEDIA", tracker.is_active("hide_played_media")),
        ("HAS_HIDE_STORY_VIEWS", tracker.is_active("hide_story_views")),
        ("HAS_HIDE_POST_VIEWS", tracker.is_active("hide_post_views")),
        ("HAS_HIDE_TYPING", has_hide_typing),
        ("HAS_HIDE_ONLINE", has_hide_online),
        ("HAS_HIDE_ONLINE_DOT", tracker.is_active("hide_online_dot")),
        ("HAS_SEND_HOOK", has_send_hook),
        ("HAS_SEND_SCHEDULED_GHOST", tracker.is_active("send_scheduled_ghost")),
        ("HAS_DISABLE_LINK_PREVIEWS", tracker.is_active("disable_link_previews")),
        ("HAS_ANTI_DELETE", has_anti_delete),
        ("HAS_SEMI_TRANSPARENT_DELETED", tracker.is_active("semi_transparent_deleted")),
        ("HAS_MSG_TEXT_HOOK", has_msg_text_hook),
        ("HAS_TRACK_EDITS", has_track_edits),
        ("HAS_COMPACT_EDIT_LABEL", tracker.is_active("compact_edit_label")),
        ("HAS_FORWARD_NO_QUOTE", has_forward_no_quote),
        ("HAS_HIDE_PHONE", has_hide_phone),
        ("HAS_HIDE_SYSTEM_ACCOUNT", tracker.is_active("hide_system_account")),
        ("HAS_STREAMER_MODE", tracker.is_active("streamer_mode")),
        ("HAS_DISABLE_SENSITIVE", tracker.is_active("disable_sensitive")),
        ("HAS_DISABLE_UPLOAD_DRAFTS", tracker.is_active("disable_upload_drafts")),
        ("HAS_FORCE_RELAY", has_force_relay),
        ("HAS_ALLOW_SCREENSHOTS", has_allow_screenshots),
        ("HAS_BYPASS_NOFORWARDS", has_bypass_noforwards),
        ("HAS_SAVE_ANY_STORY", tracker.is_active("save_any_story")),
        ("HAS_LOCAL_PREMIUM", tracker.is_active("local_premium")),
        ("HAS_UNLIMITED_STICKERS", tracker.is_active("unlimited_fav_stickers")),
        ("HAS_BLOCK_ADS", has_block_ads),
        ("HAS_HIDE_PROXY_SPONSOR", tracker.is_active("hide_proxy_sponsor")),
        ("HAS_HIDE_PREMIUM", has_hide_premium),
        ("HAS_HIDE_STORIES", has_hide_stories),
        ("HAS_HIDE_GIFT_BUTTON", tracker.is_active("hide_gift_profile") or tracker.is_active("hide_gift_chat")),
        ("HAS_HIDE_WALLET_BALANCE", tracker.is_active("hide_wallet_balance")),
        ("HAS_CHAT_ACTIONS", has_chat_actions),
        ("HAS_CHAT_LOCK", has_chat_lock),
        ("HAS_CLEAN_URLS_OPEN", has_clean_urls_open),
        ("HAS_EXTERNAL_LINKS", has_external_links),
        ("HAS_LOCK_PREVIEW", has_lock_preview),
        ("HAS_LOCK_NOTIF", has_lock_notif),
        ("HAS_CONFIRM_CALL", has_confirm_call),
        ("HAS_CONFIRM_STICKER", has_confirm_sticker),
        ("HAS_MSG_EDIT_HISTORY_MENU", has_msg_edit_history_menu),
        ("HAS_GHOST_CHAT_HEADER", has_ghost_chat_header),
        ("HAS_PROFILE_ACCOUNT_INFO", has_profile_account_info),
        ("HAS_HOME_TITLE_SERGRAM", has_home_title_sergram),
        ("HAS_GHOST_QUICK_TOGGLE", has_ghost_quick_toggle),
        ("HAS_SPLASH_INTRO", tracker.is_active("splash_intro")),
        ("HAS_HIDE_TRENDING_STICKERS", tracker.is_active("hide_trending_stickers")),
        ("HAS_HIDE_MSG_REACTIONS", tracker.is_active("hide_msg_reactions")),
        ("HAS_CHAT_INPUT_CUSTOM", tracker.is_active("chat_input_size_lines")),
        ("HAS_DISABLE_ROUNDING", tracker.is_active("disable_number_rounding")),
        ("HAS_DISABLE_VOLUME_PLAY", tracker.is_active("disable_volume_play_video")),
        ("HAS_USE_SYSTEM_EMOJI", tracker.is_active("use_system_emoji")),
        ("HAS_LIVE_TYPING", tracker.is_active("live_typing_mtproto")),
        ("HAS_CUSTOM_EMOJI", tracker.is_active("local_custom_emoji")),
        ("HAS_PROFILE_CUSTOM", tracker.is_active("profile_customization")),
        ("HAS_RUNTIME_REBRAND", tracker.is_active("runtime_rebrand")),
    ]
    patched_count = sum(1 for _, v in flags if v)
    total_count = len(flags)
    raw_ref = os.environ.get("SERGRAM_UPSTREAM_REF", "master").strip() or "master"
    safe_ref = raw_ref.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "")

    lines = [
        "package com.sergram;",
        "",
        "/* Auto-generated by apply_sergram.py — do not edit manually. */",
        "public final class SerGramBuildFeatures {",
        "    private SerGramBuildFeatures() {}",
    ]
    for name, val in flags:
        lines.append(f"    public static final boolean {name} = {'true' if val else 'false'};")
    lines.append(f"    public static final int PATCHED_COUNT = {patched_count};")
    lines.append(f"    public static final int TOTAL_COUNT = {total_count};")
    lines.append(f'    public static final String UPSTREAM_REF = "{safe_ref}";')
    lines.append("}")
    lines.append("")

    dest = tg_root / "TMessagesProj/src/main/java/com/sergram/SerGramBuildFeatures.java"
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_text("\n".join(lines), encoding="utf-8")
    log("OK", f"Generated SerGramBuildFeatures.java ({patched_count}/{total_count} feature flags active)")


def main() -> int:
    if len(sys.argv) < 2:
        print("Usage: apply_sergram.py <telegram-android-dir>", file=sys.stderr)
        return 1
    tg_root = Path(sys.argv[1]).resolve()
    overlay_dir = Path(__file__).resolve().parent
    repo_root = overlay_dir.parent

    if not (tg_root / "TMessagesProj").is_dir():
        print(f"Error: {tg_root} does not look like Telegram-Android", file=sys.stderr)
        return 1

    tracker = HookTracker()
    log("INFO", f"Patching upstream Telegram-Android at {tg_root}")
    target_pkg, has_gs = resolve_target_package(tg_root)

    patch_strings(tg_root, tracker)
    patch_locale_controller(tg_root, tracker)
    patch_package_identity(tg_root, target_pkg, has_gs, tracker)
    patch_build_vars(tg_root, tracker)
    patch_google_services(tg_root, has_gs)
    patch_abi_filters(tg_root)
    patch_signing_gradle(tg_root)
    replace_launcher_icons(tg_root, repo_root / "assets" / "sergram-logo.png")
    copy_sergram_sources(tg_root, overlay_dir)

    patch_messages_controller(tg_root, tracker)
    patch_message_object(tg_root, tracker)
    patch_flag_secure(tg_root, tracker)
    patch_send_messages_helper(tg_root, tracker)
    patch_browser_clean_urls(tg_root, tracker)
    patch_dialog_cell_lock_preview(tg_root, tracker)
    patch_notifications_lock_hide(tg_root, tracker)
    patch_voip_relay(tg_root, tracker)
    patch_voip_confirm_call(tg_root, tracker)
    patch_hide_stories(tg_root, tracker)
    patch_save_any_story(tg_root, tracker)
    patch_user_config(tg_root, tracker)
    patch_contacts_system_account(tg_root, tracker)
    patch_media_data_controller(tg_root, tracker)
    patch_chat_message_cell(tg_root, tracker)
    patch_chat_enter_view(tg_root, tracker)
    patch_android_utilities(tg_root, tracker)
    patch_photo_viewer(tg_root, tracker)
    patch_shared_config(tg_root, tracker)
    patch_hide_phone_ui(tg_root, tracker)
    patch_launch_activity_unlock(tg_root, tracker)
    patch_splash_and_intro(tg_root, tracker)
    patch_chat_actions(tg_root, tracker)
    patch_chat_message_menu(tg_root, tracker)
    patch_ghost_chat_header(tg_root, tracker)
    patch_profile_account_info(tg_root, tracker)
    patch_dialogs_activity(tg_root, tracker)
    patch_settings_entry(tg_root, tracker)
    patch_live_typing(tg_root, tracker)
    patch_custom_emoji(tg_root, tracker)
    patch_profile_customization(tg_root, tracker)

    generate_build_features(tg_root, tracker)
    tracker.print_report()

    report_path_env = os.environ.get("SERGRAM_REPORT_PATH", "").strip()
    report_path = Path(report_path_env) if report_path_env else (tg_root / "sergram-hook-report.json")
    tracker.write_json(
        report_path,
        extra={
            "target_package": target_pkg,
            "has_google_services": has_gs,
            "upstream_ref": os.environ.get("SERGRAM_UPSTREAM_REF", "master"),
        },
    )

    failures = tracker.critical_failures()
    if failures:
        names = ", ".join(f.name for f in failures)
        log("ERROR", f"Aborting build: critical hook(s) missed -> {names}")
        return 1

    log("OK", "SerGram patching completed with all critical checks passing.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
