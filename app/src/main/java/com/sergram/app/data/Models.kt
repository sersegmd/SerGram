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
            subtitle = "Master switch to stay invisible and send messages silently",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "hide_read_receipts",
            title = "Hide read receipts",
            subtitle = "Open chats without marking messages as read for others",
            defaultEnabled = true
        ),
        PrivacyToggleDef(
            key = "hide_typing",
            title = "Hide typing status",
            subtitle = "Never show \"typing...\" while writing a message",
            defaultEnabled = true
        ),
        PrivacyToggleDef(
            key = "hide_online",
            title = "Stay offline",
            subtitle = "Keep your online status hidden while Ghost mode is on",
            defaultEnabled = true
        ),
        PrivacyToggleDef(
            key = "anti_delete",
            title = "Keep deleted messages",
            subtitle = "Preserve deleted messages inside chats and the Archive",
            defaultEnabled = true
        ),
        PrivacyToggleDef(
            key = "track_edits",
            title = "Save edit history",
            subtitle = "Track every edited message with added and removed words",
            defaultEnabled = true
        ),
        PrivacyToggleDef(
            key = "allow_screenshots",
            title = "Allow screenshots",
            subtitle = "Turn off screen capture blocking inside the app",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "hide_preview_spoiler",
            title = "Blur chat previews",
            subtitle = "Mask message previews in the chat list for extra privacy",
            defaultEnabled = false
        ),
        PrivacyToggleDef(
            key = "adblock",
            title = "Message filters & clutter block",
            subtitle = "Apply your filters to incoming chats and messages",
            defaultEnabled = true
        ),
        PrivacyToggleDef(
            key = "calculator",
            title = "Built-in calculator",
            subtitle = "Send =2+2*3 as 2+2*3 = 8 automatically",
            defaultEnabled = true
        ),
        PrivacyToggleDef(
            key = "zalgo_filter",
            title = "Clean distorted text",
            subtitle = "Smooth out stacked decorative marks in incoming messages",
            defaultEnabled = true
        ),
        PrivacyToggleDef(
            key = "unread_first",
            title = "Unread chats first",
            subtitle = "Keep unread conversations pinned right beneath pinned chats",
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
