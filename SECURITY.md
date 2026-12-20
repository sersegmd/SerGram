Security Policy
Supported Versions
Use this section to tell people about which versions of your project are
currently being supported with security updates.

Version	Supported
13.4.x (latest release line)	:white_check_mark:
v13.4.x-beta.* (beta track)	:white_check_mark:
13.2.x	:x:
< 13.2	:x:
SerGram is rebased onto upstream Telegram on a regular basis, so security
updates are only issued for the newest release line (currently based on
Telegram 13.4.0, published as v13.4.x-release.* on the
Releases page). If you are
running an older line such as 13.2.x, please update to the latest release
before reporting an issue — fixes are never backported to older bases.

Beta builds (v13.4.x-beta.*) receive the same security fixes, but on a
best-effort basis and only through the next beta or stable release.

Reporting a Vulnerability
Use this section to tell people how to report a vulnerability.

Please do not open a public GitHub issue for security reports.

Report vulnerabilities through GitHub's private vulnerability reporting at:

https://github.com/sersegmd/SerGram/security/advisories/new

Private advisories are only visible to you and the maintainers until a fix
is published. If you cannot use GitHub, you can reach the maintainer through
the SerGram channel and ask to move the
conversation to a private chat.

What to include
To make the report actionable, please include:

the exact version you are running (visible in Settings → SerGram, or in
the APK version name, e.g. 13.4.0-release.3);
your device model and Android version;
clear steps to reproduce the issue, or a proof of concept;
what you believe the impact is (data leak, privilege escalation, crash,
bypass of a SerGram privacy feature, etc.);
any relevant logs, screenshots or a minimal reproduction APK/plugin.
Response timeline
Acknowledgement: within 72 hours of your report.
Status updates: at least every 7 days until the issue is resolved.
Fix release: security fixes ship in the next stable release or beta,
announced on the Releases page
and in the SerGram channel.
What to expect
If the vulnerability is accepted: we will prepare a patch, publish a
GitHub security advisory (with a CVE when applicable) and credit you in the
release changelog. If you prefer to stay anonymous, just say so in your
report and we will omit your name.
If the vulnerability is declined: we will explain why, with as much
detail as we can share.
Scope
In scope:

SerGram's own patches over upstream: privacy features (ghost mode,
anti-delete, kept deleted messages, edit history), protected-content
unlocks, folders, UI customization and the plugin system;
the plugin system itself — sandbox escapes in the JavaScript/Python
engines (SerGram-engine),
unauthorized access to plugin APIs, or a plugin reading data outside its
granted permissions;
the build scripts, patch stack and CI workflows in this repository.
Out of scope:

bugs in the upstream Telegram core — report those to Telegram's security
team (security@telegram.org) or through Telegram's bug bounty program;
bugs in the inugram base that also affect upstream inugram — report those
to the inugram project first, and we will pick the fix up on the next
rebase;
issues that require a rooted device, an unlocked bootloader, physical
access to an unlocked device, or a modified APK;
reports that the public api_id / api_hash can be extracted from the
APK — this is inherent to every open Telegram fork and is a known,
accepted property of this build;
social engineering (phishing, scam channels/bots) and spam.
