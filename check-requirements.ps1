# =====================================================================
# SerGram - requirements checker (READ-ONLY)
# =====================================================================
# Checks everything the local build needs and prints a report.
# This script does NOT modify the repository, the worktree, or any
# project file. The only filesystem action is creating + deleting a
# throwaway symbolic link inside $env:TEMP to test symlink permission.
#
# usage:
#   powershell -ExecutionPolicy Bypass -File check-requirements.ps1
#   powershell -ExecutionPolicy Bypass -File check-requirements.ps1 -Root "C:\Houssam\SerGram"
# =====================================================================
param(
    [string]$Root = ""
)

$ErrorActionPreference = "Continue"
$script:FailCount = 0
$script:WarnCount = 0

function Write-Status {
    param([string]$State, [string]$Message, [string]$Hint = "")
    switch ($State) {
        "OK"   { Write-Host ("  [OK]   " + $Message) -ForegroundColor Green }
        "FAIL" { Write-Host ("  [FAIL] " + $Message) -ForegroundColor Red; $script:FailCount++ }
        "WARN" { Write-Host ("  [WARN] " + $Message) -ForegroundColor Yellow; $script:WarnCount++ }
        "INFO" { Write-Host ("  [i]    " + $Message) -ForegroundColor Gray }
    }
    if ($Hint -ne "") { Write-Host ("         -> " + $Hint) -ForegroundColor DarkGray }
}

function Test-Cmd {
    param([string]$Name)
    return ($null -ne (Get-Command $Name -ErrorAction SilentlyContinue))
}

if ($Root -eq "") {
    $Root = Split-Path -Parent $MyInvocation.MyCommand.Path
}
$Root = (Resolve-Path $Root).Path
Write-Host ""
Write-Host "=============== SerGram requirements check ===============" -ForegroundColor Cyan
Write-Host (" repository: " + $Root)
Write-Host (" time      : " + (Get-Date -Format "yyyy-MM-dd HH:mm"))
Write-Host ""

# ------------------------------------------------------------- 1. repo layout
Write-Host "1) repository structure" -ForegroundColor Cyan
$required = @(
    "patches.toml",
    "patches\build\branding.patch",
    "patches\build\inu-build-support.patch",
    "tools\sergram\Cargo.toml",
    "engine\Cargo.toml",
    "engine\inugram\types\grants.json",
    "src\engine\public-key.spki",
    "src\fork",
    ".github\workflows\apk.yml",
    "scripts\build-apk.sh"
)
foreach ($rel in $required) {
    $p = Join-Path $Root $rel
    if (Test-Path $p) { Write-Status OK ("found " + $rel) }
    else { Write-Status FAIL ("missing " + $rel) "the zip was not extracted completely - re-extract it" }
}

# final-state sanity: rebranding really applied inside the patch stack
$branding = Join-Path $Root "patches\build\branding.patch"
if (Test-Path $branding) {
    $bp = Get-Content $branding -Raw -Encoding UTF8
    if ($bp.Contains("APP_ID = 32842137")) { Write-Status OK "branding.patch: APP_ID = 32842137 present" }
    else { Write-Status FAIL "branding.patch: APP_ID = 32842137 NOT found" "wrong/old branding.patch" }
    if ($bp.Contains('"83038f4ae8f7d7bfe6ce73b7cfe02ad4"')) { Write-Status OK "branding.patch: APP_HASH present" }
    else { Write-Status FAIL "branding.patch: APP_HASH NOT found" "wrong/old branding.patch" }
    if ($bp.Contains("com.sersegmd.sergram")) { Write-Status OK "branding.patch: package com.sersegmd.sergram present" }
    else { Write-Status FAIL "branding.patch: package id NOT found" "wrong/old branding.patch" }
    if (-not $bp.Contains("desu.inugram")) { Write-Status OK "branding.patch: no desu.inugram residue" }
    else { Write-Status FAIL "branding.patch: desu.inugram residue found" "old files - re-extract the zip" }
}

# stale identity scan (read-only)
$scanDirs = @("patches", "patches-native", "tools", "src", "engine", ".github", "scripts")
# note: patch PRE-IMAGE lines (deletion lines) legitimately contain old values,
# so old APP_ID numbers are NOT scanned here - the positive branding.patch
# checks above verify the final values instead.
$stalePatterns = @("com\.sergram\.messenger", "desu\.inugram", "ua\.entaytion", "INU_BUILD_TYPE")
$hits = @()
foreach ($dir in $scanDirs) {
    $full = Join-Path $Root $dir
    if (Test-Path $full) {
        $hits += Get-ChildItem $full -Recurse -File -ErrorAction SilentlyContinue |
            Where-Object { $_.Extension -in ".patch", ".rs", ".yml", ".yaml", ".toml", ".kt", ".java", ".xml", ".sh", ".md", ".json", ".properties" } |
            Select-String -Pattern $stalePatterns -ErrorAction SilentlyContinue
    }
}
if ($hits.Count -eq 0) { Write-Status OK "stale identity scan: 0 old references (com.sergram.messenger / desu.inugram / ...)" }
else {
    Write-Status FAIL ("stale identity scan: " + $hits.Count + " old references found")
    $hits | Select-Object -First 10 | ForEach-Object { Write-Host ("         " + $_.Path + ":" + $_.LineNumber) -ForegroundColor DarkRed }
}

# ------------------------------------------------------------- 2. core tools
Write-Host ""
Write-Host "2) core tools" -ForegroundColor Cyan
if (Test-Cmd "git") {
    $v = (git --version) 2>$null
    Write-Status OK ("git: " + $v)
    $lp = (git config --global --get core.longpaths) 2>$null
    if ($lp -eq "true") { Write-Status OK "git core.longpaths = true" }
    else { Write-Status WARN "git core.longpaths is not set" "run: git config --global core.longpaths true  (windows paths in the tree are long)" }
} else {
    Write-Status FAIL "git not installed" "install from https://git-scm.com/download/win"
}

if (Test-Cmd "cargo") {
    $cargoV = (cargo --version) 2>$null
    Write-Status OK ("cargo: " + $cargoV)
    $rustcOk = Test-Cmd "rustc"
    if ($rustcOk) {
        $rv = ((rustc --version) 2>$null) -join ""
        Write-Status OK ("rustc: " + $rv)
        if ($rv -match "rustc (\d+)\.(\d+)") {
            $rMaj = [int]$Matches[1]; $rMin = [int]$Matches[2]
            if ($rMaj -lt 1 -or ($rMaj -eq 1 -and $rMin -lt 99)) {
                Write-Status WARN "rust older than the pinned 1.99.1 channel" "run: rustup install 1.99.1"
            }
        }
    }
    $installed = (rustup target list --installed) 2>$null
    foreach ($t in @("aarch64-linux-android", "armv7-linux-androideabi")) {
        if ($installed -contains $t) { Write-Status OK ("rust target installed: " + $t) }
        else { Write-Status FAIL ("rust target missing: " + $t) ("run: rustup target add " + $t + " --toolchain 1.99.1") }
    }
    $cargoCfg = Join-Path $Root ".cargo\config.toml"
    if ((Test-Path $cargoCfg) -and ((Get-Content $cargoCfg -Raw -Encoding UTF8) -match "sergram\s*=")) {
        Write-Status OK "cargo sergram available via the repository alias (.cargo/config.toml) - run commands from the repository root"
    } else {
        $sergram = (cargo install --list) 2>$null | Select-String -Pattern "^sergram v"
        if ($sergram) { Write-Status OK "cargo sergram installed" }
        else { Write-Status FAIL "cargo sergram NOT available" "the repository must contain .cargo/config.toml with the sergram alias, or install: cargo install --path tools/sergram" }
    }
} else {
    Write-Status FAIL "cargo/rust not installed" "install from https://rustup.rs then: rustup install 1.99.1"
}

# ------------------------------------------------------------- 3. JDK
Write-Host ""
Write-Host "3) JDK" -ForegroundColor Cyan
if (Test-Cmd "java") {
    $jv = ((java -version) 2>&1 | Select-Object -First 1) -join ""
    if ($jv -match '"(1\.)?(\d+)') { $jmajor = [int]$Matches[2] } else { $jmajor = 0 }
    if ($jmajor -ge 21) { Write-Status OK ("JDK 21+: " + $jv) }
    else { Write-Status FAIL ("JDK too old or unknown: " + $jv) "install JDK 21 (https://adoptium.net) and set JAVA_HOME" }
} else {
    Write-Status FAIL "java not found on PATH" "install JDK 21 (https://adoptium.net) and set JAVA_HOME"
}
if ($env:JAVA_HOME) { Write-Status OK ("JAVA_HOME = " + $env:JAVA_HOME) }
else { Write-Status WARN "JAVA_HOME is not set" "set it to your JDK 21 folder, e.g. C:\Program Files\Eclipse Adoptium\jdk-21" }

# ------------------------------------------------------------- 4. Android SDK
Write-Host ""
Write-Host "4) Android SDK" -ForegroundColor Cyan
$sdk = $env:ANDROID_HOME
if (-not $sdk) { $sdk = $env:ANDROID_SDK_ROOT }
if (-not $sdk -and (Test-Path "$env:LOCALAPPDATA\Android\Sdk")) { $sdk = "$env:LOCALAPPDATA\Android\Sdk"; Write-Status INFO ("detected default SDK location: " + $sdk) }
if (-not $sdk) {
    Write-Status FAIL "ANDROID_HOME is not set" "install Android Studio / cmdline-tools and set ANDROID_HOME, e.g. C:\Android\Sdk"
} else {
    Write-Status OK ("ANDROID_HOME = " + $sdk)
    $components = @(
        @{ p = "platforms\android-36";           n = "platform android-36";        c = 'sdkmanager "platforms;android-36"' },
        @{ p = "build-tools\36.0.0";             n = "build-tools 36.0.0";         c = 'sdkmanager "build-tools;36.0.0"' },
        @{ p = "ndk\27.2.12479018";              n = "NDK 27.2.12479018";          c = 'sdkmanager "ndk;27.2.12479018"' },
        @{ p = "cmake\3.31.6";                   n = "CMake 3.31.6";               c = 'sdkmanager "cmake;3.31.6"' }
    )
    foreach ($comp in $components) {
        if (Test-Path (Join-Path $sdk $comp.p)) { Write-Status OK ($comp.n + " installed") }
        else { Write-Status FAIL ($comp.n + " missing") $comp.c }
    }
}

# ------------------------------------------------------------- 5. system capabilities
Write-Host ""
Write-Host "5) system capabilities" -ForegroundColor Cyan
# symlink permission probe (temp only, cleaned up immediately)
$symOk = $false
try {
    $probeTarget = Join-Path $env:TEMP "sergram_probe_target.txt"
    $probeLink = Join-Path $env:TEMP "sergram_probe_link.txt"
    Set-Content -Path $probeTarget -Value "probe" -Force
    $null = New-Item -ItemType SymbolicLink -Path $probeLink -Target $probeTarget -ErrorAction Stop
    $symOk = $true
    Remove-Item $probeLink -Force -ErrorAction SilentlyContinue
    Remove-Item $probeTarget -Force -ErrorAction SilentlyContinue
} catch {
    Remove-Item (Join-Path $env:TEMP "sergram_probe_target.txt") -Force -ErrorAction SilentlyContinue
}
if ($symOk) { Write-Status OK "symbolic links can be created (setup links fork sources)" }
else { Write-Status WARN "symbolic link creation failed" "enable Windows Developer Mode (Settings > Privacy & security > For developers) or run PowerShell as administrator" }

$drive = (Get-PSDrive -Name ($Root.Substring(0,1)) -ErrorAction SilentlyContinue)
if ($drive) {
    $freeGb = [math]::Round($drive.Free / 1GB, 1)
    if ($freeGb -ge 20) { Write-Status OK ("free disk space: " + $freeGb + " GB") }
    else { Write-Status WARN ("free disk space only " + $freeGb + " GB") "the full build needs ~20-30 GB (upstream tree + NDK build + gradle caches)" }
}

try {
    $resp = Invoke-WebRequest -Uri "https://github.com" -Method Head -TimeoutSec 10 -UseBasicParsing
    Write-Status OK "network: github.com reachable (setup fetches the pinned Telegram commit)"
} catch {
    Write-Status WARN "network: github.com not reachable right now" "cargo sergram setup needs to fetch Telegram-Android commit 4a0740dc"
}

# ------------------------------------------------------------- 6. optional files
Write-Host ""
Write-Host "6) optional / runtime files" -ForegroundColor Cyan
$gsRepo = Join-Path $Root "src\google-services.json"
$gsWork = Join-Path $Root "worktree\TMessagesProj_App\google-services.json"
if ((Test-Path $gsRepo) -or (Test-Path $gsWork)) {
    Write-Status OK "google-services.json found (Firebase / push notifications)"
    $gsPath = if (Test-Path $gsRepo) { $gsRepo } else { $gsWork }
    $gs = Get-Content $gsPath -Raw -Encoding UTF8
    if ($gs.Contains("com.sersegmd.sergram")) { Write-Status OK "google-services.json package_name = com.sersegmd.sergram" }
    else { Write-Status WARN "google-services.json has a different package_name" "recreate the Firebase app with package com.sersegmd.sergram and re-download the file" }
} else {
    Write-Status WARN "google-services.json not found" "gradle fails without it - see MANUAL-STEPS-AR.md section 5 (Firebase)"
}

if (Test-Path (Join-Path $Root "worktree")) {
    Write-Status INFO "worktree/ exists - if setup ever says 'Local stack differs from patches.toml', run: cargo sergram setup --force"
} else {
    Write-Status INFO "worktree/ not created yet - run: cargo sergram setup"
}

# ------------------------------------------------------------- summary
Write-Host ""
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host (" result: " + $script:FailCount + " fail, " + $script:WarnCount + " warn") -ForegroundColor $(if ($script:FailCount -gt 0) { "Red" } elseif ($script:WarnCount -gt 0) { "Yellow" } else { "Green" })
if ($script:FailCount -gt 0) {
    Write-Host " fix the [FAIL] items above, then run this script again." -ForegroundColor Red
    exit 1
} elseif ($script:WarnCount -gt 0) {
    Write-Host " you can proceed, but review the [WARN] items." -ForegroundColor Yellow
    exit 0
} else {
    Write-Host " everything ready - continue with MANUAL-STEPS-AR.md section 4." -ForegroundColor Green
    exit 0
}
