package com.sergram.app.data

data class FeatureItem(
    val id: String,
    val name: String,
    val status: String,
    val details: String,
    val category: String
)

data class ChangelogRelease(
    val id: String,
    val date: String,
    val en: List<String>,
    val uk: List<String>
)

data class PermissionItem(
    val id: String,
    val title: String,
    val tier: String,
    val description: String
)

enum class FilterActionMode(val label: String) {
    REMOVE("Remove"),
    BLUR("Blur"),
    HIDE("Hide")
}

data class MessageFilterRule(
    val id: String,
    val name: String,
    val phrase: String,
    val mode: FilterActionMode,
    val enabled: Boolean = true
)

enum class NavBarStyle(val label: String) {
    FLOATING_PILL("Floating"),
    MATERIAL_3("Classic")
}

enum class ChangelogLang(val code: String, val label: String) {
    EN("en", "EN"),
    UK("uk", "UK")
}

data class PrivacyToggleDef(
    val key: String,
    val title: String,
    val subtitle: String,
    val defaultEnabled: Boolean = false
)

object SerGramDefaults {
    val privacyToggles = listOf(
        PrivacyToggleDef(
            key = "ghost_mode",
            title = "Ghost mode",
            subtitle = "Hide read receipts, story views, online status and typing",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "anti_delete",
            title = "Keep deleted messages",
            subtitle = "Save deleted messages and see earlier versions of edits",
            defaultEnabled = true
        ),
        PrivacyToggleDef(
            key = "allow_screenshots",
            title = "Allow screenshots",
            subtitle = "Take screenshots inside private and protected chats",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "adblock",
            title = "Block ads & clutter",
            subtitle = "Hide sponsored posts, promo chats and banners",
            defaultEnabled = true
        ),
        PrivacyToggleDef(
            key = "protected_chats",
            title = "Save protected content",
            subtitle = "Copy, forward and save media from restricted chats",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "strip_metadata",
            title = "Clean photo & video info",
            subtitle = "Remove location, camera and date details before sending",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "force_relay",
            title = "Private call routing",
            subtitle = "Keep your network address hidden during calls",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "zalgo_filter",
            title = "Clean distorted text",
            subtitle = "Smooth out stacked decorative marks in chats",
            defaultEnabled = false
        )
    )

    val defaultFilterRules = listOf(
        MessageFilterRule(
            id = "rule_sponsored",
            name = "Sponsored posts",
            phrase = "#sponsored",
            mode = FilterActionMode.HIDE,
            enabled = true
        ),
        MessageFilterRule(
            id = "rule_promo",
            name = "Promo word",
            phrase = "promo code",
            mode = FilterActionMode.REMOVE,
            enabled = true
        ),
        MessageFilterRule(
            id = "rule_spoiler",
            name = "Spoiler tag",
            phrase = "[spoiler]",
            mode = FilterActionMode.BLUR,
            enabled = false
        )
    )
}
