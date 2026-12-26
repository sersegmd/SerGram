package com.sergram.app.data

data class FeatureItem(
    val id: String,
    val name: String,
    val status: String,
    val details: String,
    val category: String,
    val origin: String
)

data class ChangelogRelease(
    val id: String,
    val date: String,
    val en: List<String>,
    val uk: List<String>
)

data class GrantItem(
    val name: String,
    val scopes: String,
    val tier: String,
    val tierWhenUnscoped: String,
    val description: String,
    val refusesTakeover: Boolean,
    val values: List<String>
)

data class GrantsCatalog(
    val pluginApi: Int,
    val takeoverPrefixes: List<String>,
    val takeoverNames: List<String>,
    val undeliverableUpdates: List<String>,
    val grants: List<GrantItem>
)

data class PatchAreaStat(
    val area: String,
    val count: Int
)

data class ScannerMeta(
    val version: String,
    val digests: Map<String, String>
)

data class RepoMeta(
    val versionName: String,
    val totalPatches: Int,
    val patchAreas: List<PatchAreaStat>,
    val scanner: ScannerMeta
)

enum class RegexActionMode(val label: String) {
    CLEAN("Clean"),
    SPOILER("Spoiler"),
    HIDE("Hide")
}

data class RegexRule(
    val id: String,
    val name: String,
    val pattern: String,
    val mode: RegexActionMode,
    val enabled: Boolean = true
)

enum class NavBarStyle(val label: String) {
    FLOATING_PILL("Floating Pill"),
    MATERIAL_3("Material 3")
}

enum class ChangelogLang(val code: String, val label: String) {
    EN("en", "EN"),
    UK("uk", "UK")
}

data class PrivacyToggleDef(
    val key: String,
    val featureId: String,
    val title: String,
    val subtitle: String,
    val defaultEnabled: Boolean = false
)

object SerGramDefaults {
    val privacyToggles = listOf(
        PrivacyToggleDef(
            key = "ghost_mode",
            featureId = "FE001",
            title = "Ghost mode",
            subtitle = "Hide read receipts, story views, online status & typing",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "anti_delete",
            featureId = "FE002",
            title = "Anti-deletion & edit history",
            subtitle = "Keep deleted messages and highlight word-level edits",
            defaultEnabled = true
        ),
        PrivacyToggleDef(
            key = "allow_screenshots",
            featureId = "FE027",
            title = "Screenshots anywhere",
            subtitle = "Disable FLAG_SECURE in protected windows & secret chats",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "adblock",
            featureId = "FE012",
            title = "AdBlock & clutter filter",
            subtitle = "Hide sponsored messages, proxy sponsor & promo banners",
            defaultEnabled = true
        ),
        PrivacyToggleDef(
            key = "protected_chats",
            featureId = "FE028",
            title = "Protected chats bypass",
            subtitle = "Copy, forward and save media from restricted channels",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "strip_metadata",
            featureId = "FE198",
            title = "Remove media metadata",
            subtitle = "Strip EXIF location, camera and date tags before sending",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "force_relay",
            featureId = "FE008",
            title = "Force relay calls",
            subtitle = "Route voice & video calls through Telegram relays to hide IP",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "zalgo_filter",
            featureId = "FE114",
            title = "Zalgo filter",
            subtitle = "Limit stacked diacritics in messages, names and previews",
            defaultEnabled = false
        )
    )

    val defaultRegexRules = listOf(
        RegexRule(
            id = "rule_promo",
            name = "Sponsored tag",
            pattern = "(?i)#(ad|sponsored|promo)\\b",
            mode = RegexActionMode.HIDE,
            enabled = true
        ),
        RegexRule(
            id = "rule_ref",
            name = "Tracking query",
            pattern = "[?&](utm_\\w+|ref|fbclid)=[^&\\s]+",
            mode = RegexActionMode.CLEAN,
            enabled = true
        ),
        RegexRule(
            id = "rule_spoiler",
            name = "Spoiler marker",
            pattern = "(?i)\\[spoiler\\][^\\[]*",
            mode = RegexActionMode.SPOILER,
            enabled = false
        )
    )
}
