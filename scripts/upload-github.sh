#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# SerGram — publish this repository to GitHub as sersegmd/SerGram
#
# One-shot script: initializes git, commits everything (android patch stack,
# vendored engine/, build scripts, CI workflows), creates the GitHub repo and
# pushes. Re-runnable: re-committing and pushing later works the same way.
#
# usage:
#   build/upload-github.sh                       # interactive (prompts once)
#   GH_TOKEN=ghp_xxx build/upload-github.sh      # non-interactive
#   PRIVATE=1 build/upload-github.sh             # create a private repo
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

OWNER="sersegmd"
REPO="SerGram"
BRANCH="main"

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"

log() { printf '\033[1;35m[sergram]\033[0m %s\n' "$*"; }
fail() { printf '\033[1;31m[sergram] ERROR:\033[0m %s\n' "$*" >&2; exit 1; }

command -v git >/dev/null 2>&1 || fail "git not found"
command -v gh >/dev/null 2>&1 || fail "GitHub CLI (gh) not found — install from https://cli.github.com"

# ── 1. authentication ────────────────────────────────────────────────────────
if [ -n "${GH_TOKEN:-}" ]; then
  export GH_TOKEN
  log "using GH_TOKEN from the environment"
elif gh auth status >/dev/null 2>&1; then
  log "using existing gh authentication"
else
  fail "no GitHub auth: set GH_TOKEN or run 'gh auth login' first"
fi

GH_USER="$(gh api user --jq .login)"
log "authenticated as ${GH_USER}"

# ── 2. sanity: identity files that must exist before the first push ─────────
for f in patches.toml tools/sergram/Cargo.toml engine/Cargo.toml \
         src/engine/public-key.spki .github/workflows/apk.yml .github/workflows/engines.yml; do
  [ -e "$f" ] || fail "required file missing: $f"
done
log "repository structure verified (patch stack + vendored engine + CI workflows)"

# ── 3. git identity + initial commit ─────────────────────────────────────────
git init -b "$BRANCH" 2>/dev/null || git init
git config user.name  "${GIT_AUTHOR_NAME:-sersegmd}"
git config user.email "${GIT_AUTHOR_EMAIL:-${GH_USER}@users.noreply.github.com}"

if [ -z "$(git status --porcelain 2>/dev/null | head -1)" ]; then
  log "working tree clean — nothing to commit"
else
  git add -A
  git commit -m "SerGram: android patch stack + vendored plugin engine + build tooling"
  log "committed $(git rev-parse --short HEAD)"
fi

# ── 4. create the GitHub repository (first run only) ─────────────────────────
VISIBILITY="public"
[ "${PRIVATE:-0}" = "1" ] && VISIBILITY="private"
if gh repo view "$OWNER/$REPO" >/dev/null 2>&1; then
  log "repository $OWNER/$REPO already exists — skipping creation"
else
  log "creating ${VISIBILITY} repository $OWNER/$REPO"
  gh repo create "$OWNER/$REPO" --$VISIBILITY \
    --description "SerGram — an independent power-user Telegram client for Android (patch stack + plugin engine)" \
    --homepage "https://t.me/SeerGram"
fi

git remote remove origin 2>/dev/null || true
git remote add origin "https://github.com/$OWNER/$REPO.git"

# ── 5. push ──────────────────────────────────────────────────────────────────
log "force-pushing $BRANCH to origin (replaces any existing remote content)"
git push --force -u origin "$BRANCH"

log "pushed. repository: https://github.com/$OWNER/$REPO"

# ── 6. post-push checklist (CI secrets / variables) ──────────────────────────
cat <<'NOTE'

──────────────────────────────────────────────────────────────────────────────
 next steps — configure these once in GitHub → Settings (CI uses them):

 Secrets (repo → Settings → Secrets and variables → Actions):
   KEYSTORE_BASE64        base64 of your release keystore (CI signs APKs)
   KEYSTORE_PASSWORD      keystore password
   KEY_PASSWORD           key password
   GOOGLE_SERVICES_JSON   google-services.json content (Firebase / push)
   ENGINE_SIGNING_KEY     engine pack signing key (engine releases only)
   ENGINE_MIRROR_BOT_TOKEN  telegram bot token for the @SeerGram mirror (optional)

 Variables (repo → Settings → Secrets and variables → Actions → Variables):
   SERGRAM_DAY_STATE      optional, pins the daily version counter
   SERGRAM_TRACK_STATE    optional, pins the release track counter
   LAST_RELEASE_SHA       set by CI after the first release

 Release flows:
   • APK:        Actions → "Build APK" → run with mode release or release+tg
   • Engine packs: Actions → "Build signed engine packs" (requires an APK
                   release commit as android_commit input)
──────────────────────────────────────────────────────────────────────────────
NOTE
