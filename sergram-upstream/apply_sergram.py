#!/usr/bin/env python3
import json
import os
import re
import shutil
import sys
from pathlib import Path

APP_NAME = "SerGram"
APP_NAME_BETA = "SerGram Beta"
DEFAULT_APP_ID = "com.sersegmd.sergram"
ORIG_APP_ID = "org.telegram.messenger"


def log(tag: str, msg: str) -> None:
    print(f"[{tag}] {msg}", flush=True)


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
        log("SKIP", f"{label}: unchanged")
        return False
    if not check_brace_balance(new_text):
        log("WARN", f"{label}: brace balance check failed, keeping original {path.name}")
        return False
    path.write_text(new_text, encoding="utf-8")
    log("OK", f"{label}: patched {path.name}")
    return True


def resolve_target_package(tg_root: Path) -> str:
    gs_candidates = [
        tg_root / "TMessagesProj_App" / "google-services.json",
        tg_root / "TMessagesProj" / "google-services.json",
    ]
    for gs in gs_candidates:
        if gs.is_file():
            try:
                data = json.loads(gs.read_text(encoding="utf-8"))
                clients = data.get("client", [])
                for c in clients:
                    pkg = (
                        c.get("client_info", {})
                        .get("android_client_info", {})
                        .get("package_name", "")
                        .strip()
                    )
                    if pkg:
                        log("OK", f"Matched applicationId to google-services.json: {pkg}")
                        return pkg
            except Exception as exc:
                log("WARN", f"Could not parse {gs}: {exc}")
    log("INFO", f"Using default applicationId: {DEFAULT_APP_ID}")
    return DEFAULT_APP_ID


def patch_strings(tg_root: Path) -> None:
    res_dir = tg_root / "TMessagesProj" / "src" / "main" / "res"
    if not res_dir.is_dir():
        log("WARN", "res directory not found, skipping string branding")
        return
    replacements = {
        "AppName": APP_NAME,
        "AppNameBeta": APP_NAME_BETA,
        "Page1Title": APP_NAME,
        "AppUpdate": f"Update {APP_NAME}",
        "AppUpdateBeta": f"Update {APP_NAME_BETA}",
    }
    changed = 0
    for xml in res_dir.glob("values*/strings.xml"):
        txt = xml.read_text(encoding="utf-8", errors="replace")
        orig = txt
        for key, val in replacements.items():
            txt = re.sub(
                rf'(<string\s+name="{key}"[^>]*>).*?(</string>)',
                rf"\g<1>{val}\g<2>",
                txt,
                flags=re.DOTALL,
            )
        if txt != orig:
            xml.write_text(txt, encoding="utf-8")
            changed += 1
    log("OK", f"Branded strings to '{APP_NAME}' across {changed} locale files")


def patch_package_identity(tg_root: Path, target_pkg: str) -> None:
    if target_pkg == ORIG_APP_ID:
        log("INFO", f"Target package equals upstream ({ORIG_APP_ID}), skipping package rename")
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
        safe_write_java(contacts, txt, new_txt, "ContactsController accountType")

    app_gradle = tg_root / "TMessagesProj_App/build.gradle"
    if app_gradle.is_file():
        txt = app_gradle.read_text(encoding="utf-8")
        new_txt = re.sub(
            r'applicationId\s*=\s*"org\.telegram\.messenger[^"]*"',
            f'applicationId = "{target_pkg}"',
            txt,
        )
        new_txt = re.sub(
            r'applicationId\s+"org\.telegram\.messenger[^"]*"',
            f'applicationId "{target_pkg}"',
            new_txt,
        )
        if new_txt != txt:
            app_gradle.write_text(new_txt, encoding="utf-8")
            log("OK", f"Updated TMessagesProj_App/build.gradle applicationId -> {target_pkg}")
        else:
            log("WARN", "Did not find org.telegram.messenger applicationId in TMessagesProj_App/build.gradle")


def patch_build_vars(tg_root: Path) -> None:
    build_vars = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java"
    if not build_vars.is_file():
        log("WARN", "BuildVars.java not found")
        return
    api_id = os.environ.get("TELEGRAM_API_ID", "").strip()
    api_hash = os.environ.get("TELEGRAM_API_HASH", "").strip()
    txt = build_vars.read_text(encoding="utf-8")
    new_txt = txt

    if api_id.isdigit() and api_hash:
        new_txt = re.sub(
            r"(public\s+static\s+int\s+APP_ID\s*=\s*)[^;]+;",
            rf"\g<1>{api_id};",
            new_txt,
        )
        escaped_hash = api_hash.replace("\\", "\\\\").replace('"', '\\"')
        new_txt = re.sub(
            r'(public\s+static\s+String\s+APP_HASH\s*=\s*)"[^"]*";',
            rf'\g<1>"{escaped_hash}";',
            new_txt,
        )
        log("INFO", "Injecting TELEGRAM_API_ID and TELEGRAM_API_HASH into BuildVars.java")
    else:
        log("WARN", "TELEGRAM_API_ID / TELEGRAM_API_HASH missing; keeping upstream BuildVars values")

    new_txt = re.sub(
        r"(public\s+static\s+boolean\s+CHECK_UPDATES\s*=\s*)true;",
        r"\g<1>false;",
        new_txt,
    )
    safe_write_java(build_vars, txt, new_txt, "BuildVars credentials & update check")


def patch_signing_gradle(tg_root: Path) -> None:
    app_gradle = tg_root / "TMessagesProj_App/build.gradle"
    if not app_gradle.is_file():
        return
    txt = app_gradle.read_text(encoding="utf-8")
    if "SERGRAM_SIGNING_CONFIG" in txt:
        log("SKIP", "TMessagesProj_App/build.gradle signing already patched")
        return

    store_file = os.environ.get("SERGRAM_STORE_FILE", "").strip()
    if not store_file:
        log("INFO", "No SERGRAM_STORE_FILE set; leaving upstream signingConfigs untouched")
        return

    injection = """
// SERGRAM_SIGNING_CONFIG
android {
    signingConfigs {
        sergramRelease {
            storeFile file(System.getenv('SERGRAM_STORE_FILE'))
            storePassword System.getenv('SERGRAM_STORE_PASSWORD') ?: ''
            keyAlias System.getenv('SERGRAM_KEY_ALIAS') ?: ''
            keyPassword System.getenv('SERGRAM_KEY_PASSWORD') ?: ''
        }
    }
    buildTypes {
        release {
            signingConfig signingConfigs.sergramRelease
        }
        debug {
            signingConfig signingConfigs.sergramRelease
        }
    }
}
"""
    app_gradle.write_text(txt + "\n" + injection, encoding="utf-8")
    log("OK", "Configured release signing from existing GitHub Secrets")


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


def patch_google_services(tg_root: Path) -> None:
    gs_app = tg_root / "TMessagesProj_App/google-services.json"
    app_gradle = tg_root / "TMessagesProj_App/build.gradle"
    if gs_app.is_file() and gs_app.stat().st_size > 0:
        log("OK", "Using provided google-services.json")
        return
    if app_gradle.is_file():
        txt = app_gradle.read_text(encoding="utf-8")
        new_txt = re.sub(
            r"^\s*apply\s+plugin:\s*['\"]com\.google\.gms\.google-services['\"]\s*$",
            "// apply plugin: 'com.google.gms.google-services' (disabled: secret missing)",
            txt,
            flags=re.MULTILINE,
        )
        if new_txt != txt:
            app_gradle.write_text(new_txt, encoding="utf-8")
            log("WARN", "google-services.json missing; disabled google-services plugin so build continues")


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

    log("OK", f"Applied SerGram launcher icon assets ({updated} files updated)")


def copy_sergram_sources(tg_root: Path, overlay_dir: Path) -> None:
    dest = tg_root / "TMessagesProj/src/main/java/com/sergram"
    dest.mkdir(parents=True, exist_ok=True)
    for src in ("SerGramConfig.java", "SerGramSettingsActivity.java"):
        shutil.copy2(overlay_dir / src, dest / src)
    log("OK", "Copied SerGramConfig.java and SerGramSettingsActivity.java into TMessagesProj")


def inject_after_method_open(text: str, pattern: str, snippet: str, marker: str) -> tuple[str, bool]:
    if marker in text:
        return text, False
    match = re.search(pattern, text, flags=re.DOTALL)
    if not match:
        return text, False
    pos = match.end()
    new_text = text[:pos] + f"\n        // {marker}\n        {snippet}\n" + text[pos:]
    return new_text, True


def patch_messages_controller(tg_root: Path) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java"
    if not path.is_file():
        log("WARN", "MessagesController.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig

    # 1. Ghost mode: hide read receipts
    txt, ok = inject_after_method_open(
        txt,
        r"public\s+void\s+markDialogAsRead\s*\([^)]*final\s+long\s+did[^)]*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldHideRead()) { return; }",
        "SERGRAM_HIDE_READ",
    )
    if not ok and "SERGRAM_HIDE_READ" not in txt:
        log("WARN", "markDialogAsRead signature did not match")

    # 2. Ghost mode: hide typing / chat action
    txt, ok = inject_after_method_open(
        txt,
        r"public\s+void\s+sendTyping\s*\([^)]*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldHideTyping()) { return; }",
        "SERGRAM_HIDE_TYPING",
    )
    if not ok and "SERGRAM_HIDE_TYPING" not in txt:
        log("WARN", "sendTyping signature did not match")

    # 3. Ad blocker: skip sponsored messages fetch
    txt, ok = inject_after_method_open(
        txt,
        r"public\s+void\s+getSponsoredMessages\s*\([^)]*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldBlockAds()) { return; }",
        "SERGRAM_BLOCK_ADS",
    )
    if not ok and "SERGRAM_BLOCK_ADS" not in txt:
        log("WARN", "getSponsoredMessages signature did not match")

    # 4. Bypass chat no-forwards restriction
    txt, ok = inject_after_method_open(
        txt,
        r"public\s+boolean\s+isChatNoForwards\s*\([^)]*\)\s*\{",
        "if (com.sergram.SerGramConfig.shouldBypassNoForwards()) { return false; }",
        "SERGRAM_BYPASS_NOFORWARDS_CHAT",
    )
    if not ok and "SERGRAM_BYPASS_NOFORWARDS_CHAT" not in txt:
        log("WARN", "isChatNoForwards signature did not match")

    # 5. Anti-delete: skip remote TL_updateDeleteMessages / TL_updateDeleteChannelMessages processing
    if "SERGRAM_ANTI_DELETE" not in txt:
        new_txt, count = re.subn(
            r"(else\s+)?if\s*\(\s*update\s+instanceof\s+TLRPC\.TL_updateDeleteMessages\s*\)\s*\{",
            lambda m: (
                f"{m.group(1) or ''}if (update instanceof TLRPC.TL_updateDeleteMessages) {{\n"
                f"                // SERGRAM_ANTI_DELETE\n"
                f"                if (com.sergram.SerGramConfig.shouldKeepDeleted()) {{ continue; }}"
            ),
            txt,
            count=1,
        )
        if count > 0:
            txt = new_txt
        new_txt, count2 = re.subn(
            r"(else\s+)?if\s*\(\s*update\s+instanceof\s+TLRPC\.TL_updateDeleteChannelMessages\s*\)\s*\{",
            lambda m: (
                f"{m.group(1) or ''}if (update instanceof TLRPC.TL_updateDeleteChannelMessages) {{\n"
                f"                // SERGRAM_ANTI_DELETE_CH\n"
                f"                if (com.sergram.SerGramConfig.shouldKeepDeleted()) {{ continue; }}"
            ),
            txt,
            count=1,
        )
        if count2 > 0:
            txt = new_txt
        if count == 0 and count2 == 0:
            log("WARN", "TL_updateDeleteMessages blocks not matched in MessagesController.java")

    # 6. Ghost mode: keep online status offline
    if "SERGRAM_HIDE_ONLINE" not in txt:
        new_txt, count_online = re.subn(
            r"(req\.offline\s*=\s*false;)",
            r"req.offline = com.sergram.SerGramConfig.shouldHideOnline(); /* SERGRAM_HIDE_ONLINE */",
            txt,
        )
        if count_online > 0:
            txt = new_txt

    safe_write_java(path, orig, txt, "MessagesController privacy & anti-delete hooks")


def patch_message_object(tg_root: Path) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/MessageObject.java"
    if not path.is_file():
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig
    if "SERGRAM_BYPASS_NOFORWARDS_MSG" not in txt:
        txt = re.sub(
            r"if\s*\(\s*messageOwner\.noforwards\s*\)\s*\{",
            "if (messageOwner.noforwards && !com.sergram.SerGramConfig.shouldBypassNoForwards()) { /* SERGRAM_BYPASS_NOFORWARDS_MSG */",
            txt,
        )
    safe_write_java(path, orig, txt, "MessageObject bypass noforwards")


def patch_flag_secure(tg_root: Path) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/FlagSecureReason.java"
    if not path.is_file():
        log("WARN", "FlagSecureReason.java not found")
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig
    txt, _ = inject_after_method_open(
        txt,
        r"public\s+static\s+boolean\s+isSecuredNow\s*\([^)]*\)\s*\{",
        "if (com.sergram.SerGramConfig.isAllowScreenshots()) { return false; }",
        "SERGRAM_ALLOW_SCREENSHOTS",
    )
    safe_write_java(path, orig, txt, "FlagSecureReason allow screenshots")


def patch_send_messages_helper(tg_root: Path) -> None:
    path = tg_root / "TMessagesProj/src/main/java/org/telegram/messenger/SendMessagesHelper.java"
    if not path.is_file():
        return
    orig = path.read_text(encoding="utf-8")
    txt = orig
    txt, _ = inject_after_method_open(
        txt,
        r"public\s+void\s+sendMessage\s*\(\s*SendMessageParams\s+params\s*\)\s*\{",
        "if (params != null && com.sergram.SerGramConfig.shouldSendSilent()) { params.notify = false; }\n"
        "        if (params != null && params.message != null) { params.message = com.sergram.SerGramConfig.processOutgoingText(params.message); }",
        "SERGRAM_SEND_HOOK",
    )
    safe_write_java(path, orig, txt, "SendMessagesHelper silent send, Zalgo & calculator")


def patch_settings_entry(tg_root: Path) -> None:
    candidates = [
        tg_root / "TMessagesProj/src/main/java/org/telegram/ui/PrivacySettingsActivity.java",
        tg_root / "TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java",
    ]
    for path in candidates:
        if not path.is_file():
            continue
        orig = path.read_text(encoding="utf-8")
        txt = orig
        marker = "SERGRAM_SETTINGS_MENU"
        if marker in txt:
            log("SKIP", f"{path.name}: SerGram settings menu already added")
            continue

        menu_added = False
        m_click = re.search(
            r"public\s+void\s+onItemClick\s*\(\s*int\s+id\s*\)\s*\{",
            txt,
        )
        if m_click:
            txt = (
                txt[: m_click.end()]
                + f"\n                // {marker}\n"
                + "                if (id == 991001) { presentFragment(new com.sergram.SerGramSettingsActivity()); return; }"
                + txt[m_click.end() :]
            )
            menu_added = True

        if menu_added:
            drawable_dir = tg_root / "TMessagesProj/src/main/res/drawable"
            icon_name = "msg_secret" if (drawable_dir / "msg_secret.xml").exists() or (drawable_dir / "msg_secret.png").exists() else "ic_ab_other"
            m_create = re.search(r"(\w+)\s*=\s*actionBar\.createMenu\(\)\s*;", txt)
            if m_create:
                menu_var = m_create.group(1)
                insert_at = m_create.end()
                txt = (
                    txt[:insert_at]
                    + f'\n        {menu_var}.addItem(991001, org.telegram.messenger.R.drawable.{icon_name}).setContentDescription("SerGram Settings");'
                    + txt[insert_at:]
                )
            else:
                m_ab = re.search(r"actionBar\.setActionBarMenuOnItemClick\([^;]*\);", txt, flags=re.DOTALL)
                if m_ab:
                    txt = (
                        txt[: m_ab.end()]
                        + '\n        org.telegram.ui.ActionBar.ActionBarMenu sergramMenu = actionBar.createMenu();\n'
                        + f'        sergramMenu.addItem(991001, org.telegram.messenger.R.drawable.{icon_name}).setContentDescription("SerGram Settings");'
                        + txt[m_ab.end() :]
                    )
                else:
                    log("WARN", f"{path.name}: could not find anchor for SerGram menu button")
                    continue

            safe_write_java(path, orig, txt, f"{path.name} SerGram Settings menu button")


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

    log("INFO", f"Patching upstream Telegram-Android at {tg_root}")
    target_pkg = resolve_target_package(tg_root)
    patch_strings(tg_root)
    patch_package_identity(tg_root, target_pkg)
    patch_build_vars(tg_root)
    patch_google_services(tg_root)
    patch_abi_filters(tg_root)
    patch_signing_gradle(tg_root)
    replace_launcher_icons(tg_root, repo_root / "assets" / "sergram-logo.png")
    copy_sergram_sources(tg_root, overlay_dir)
    patch_messages_controller(tg_root)
    patch_message_object(tg_root)
    patch_flag_secure(tg_root)
    patch_send_messages_helper(tg_root)
    patch_settings_entry(tg_root)
    log("OK", "SerGram upstream patching finished successfully.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
