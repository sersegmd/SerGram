#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# SerGram — local release APK build
#
# Builds a release APK through the real patch stack, exactly as CI does:
# setup → engine bridge → prepare-host → host build with external engines.
# Never run a bare ./gradlew inside worktree/.
#
# usage:
#   build/build-apk.sh                # arm64-v8a release preview
#   build/build-apk.sh --abi armeabi-v7a
#   build/build-apk.sh --beta         # beta track
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"

log() { printf '\033[1;35m[sergram]\033[0m %s\n' "$*"; }
fail() { printf '\033[1;31m[sergram] ERROR:\033[0m %s\n' "$*" >&2; exit 1; }

# ── 1. prerequisites ─────────────────────────────────────────────────────────
command -v cargo >/dev/null 2>&1 || fail "rust/cargo not found — install from https://rustup.rs"
command -v java >/dev/null 2>&1 || fail "java not found — JDK 21 required"
java_ver="$(java -version 2>&1 | head -1 | sed -E 's/.*"([0-9]+)\..*/\1/')"
[ "${java_ver:-0}" -ge 17 ] || fail "JDK 17+ required (21 recommended), found: $java_ver"
[ -n "${ANDROID_HOME:-}" ] || [ -n "${ANDROID_SDK_ROOT:-}" ] || fail "ANDROID_HOME not set — install the Android SDK"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT}}"

log "checking SDK packages (platform 36, build-tools 36.0.0, NDK 27.2.12479018, CMake 3.31.6)"
for pkg_dir in "platforms/android-36" "build-tools/36.0.0" "ndk/27.2.12479018" "cmake/3.31.6"; do
  [ -d "$SDK/$pkg_dir" ] || fail "missing SDK component: $SDK/$pkg_dir — run: sdkmanager \"platforms;android-36\" \"build-tools;36.0.0\" \"ndk;27.2.12479018\" \"cmake;3.31.6\""
done

# ── 2. patch stack setup (idempotent) ────────────────────────────────────────
if [ ! -d worktree ]; then
  log "materializing the stock tree and replaying the patch stack (cargo sergram setup)"
  cargo sergram setup
else
  log "worktree/ already present — skipping setup (delete it to force a fresh setup)"
fi

# ── 3. vendored engine: bridge trust + prepare host ─────────────────────────
[ -f engine/Cargo.toml ] || fail "vendored engine/ sources missing from this repository"
log "trusting the pinned bridge public key"
cargo run --locked --manifest-path engine/Cargo.toml -- bridge trust
log "preparing external-engine host sources (--apply --fetch)"
cargo sergram prepare-host --apply --fetch

# ── 4. host APK build through the wrapper ────────────────────────────────────
log "building the release APK (external-engine host)"
cargo sergram build-apk "$@"

log "done — APK and version info are under out/"
