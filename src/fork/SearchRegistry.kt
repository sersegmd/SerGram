package com.sersegmd.sergram

import android.content.Intent
import com.sersegmd.sergram.helpers.security.ParanoiaHelper
import com.sersegmd.sergram.helpers.security.PasscodeHelper
import com.sersegmd.sergram.ui.BookmarksManagerActivity
import com.sersegmd.sergram.ui.settings.AdditionalSettingsActivity
import com.sersegmd.sergram.ui.settings.AiEditorSettingsActivity
import com.sersegmd.sergram.ui.settings.AiSettingsActivity
import com.sersegmd.sergram.ui.settings.AiSummarySettingsActivity
import com.sersegmd.sergram.ui.settings.AiVoiceSettingsActivity
import com.sersegmd.sergram.ui.settings.AntiDeletionSettingsActivity
import com.sersegmd.sergram.ui.settings.BackupSettingsActivity
import com.sersegmd.sergram.ui.settings.CacheManagementSettingsActivity
import com.sersegmd.sergram.ui.settings.CameraSoundSettingsActivity
import com.sersegmd.sergram.ui.settings.Schemas
import com.sersegmd.sergram.ui.settings.ChatHeaderSettingsActivity
import com.sersegmd.sergram.ui.settings.DebugSettingsActivity
import com.sersegmd.sergram.ui.settings.DialogsMenuOrderActivity
import com.sersegmd.sergram.ui.settings.FeedExcludedChannelsSettingsActivity
import com.sersegmd.sergram.ui.settings.GhostModeSettingsActivity
import com.sersegmd.sergram.ui.settings.InuSettingsActivity
import com.sersegmd.sergram.ui.settings.Material3SettingsActivity
import com.sersegmd.sergram.ui.settings.MessageDesignSettingsActivity
import com.sersegmd.sergram.ui.settings.DrawerMenuOrderActivity
import com.sersegmd.sergram.ui.settings.PillStackSettingsActivity
import com.sersegmd.sergram.ui.settings.ParanoiaActivity
// #if PLUGINS
import com.sersegmd.sergram.ui.settings.PluginsActivity
// #endif
import com.sersegmd.sergram.ui.settings.RegexFilterSettingsActivity
import com.sersegmd.sergram.ui.settings.SettingsPageActivity
import com.sersegmd.sergram.ui.settings.TranslatorSettingsActivity
import com.sersegmd.sergram.ui.settings.WeatherLocationActivity
import com.sersegmd.sergram.ui.settings.fonts.FontStackActivity
import com.sersegmd.sergram.ui.settings.fonts.FontsSettingsActivity
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.LaunchActivity
import org.telegram.ui.ProfileActivity
import java.lang.ref.WeakReference

object SearchRegistry {
    // sergram: aliases are retired slugs that still resolve to this target, so legacy tg://entinySettings links keep working
    data class Entry(
        val slug: String,
        val titleRes: Int = 0,
        val itemId: Int = -1,
        val aliases: List<String> = emptyList(),
        val visible: (() -> Boolean)? = null,
    )

    data class Page(
        val slug: String,
        val titleRes: Int,
        val iconRes: Int,
        val factory: () -> SettingsPageActivity,
        val entries: List<Entry> = emptyList(),
        val aliases: List<String> = emptyList(),
        val autoCollect: Boolean = true,
        val parentTitleRes: Int = 0,
    )

    private val pages: List<Page> by lazy {
        buildList {
            add(AdditionalSettingsActivity.PAGE)
            add(com.sersegmd.sergram.ui.spoof.DeviceSpoofSettingsActivity.PAGE)
            add(CacheManagementSettingsActivity.PAGE)
            add(DebugSettingsActivity.PAGE)
            add(InuSettingsActivity.PAGE)
            add(Schemas.INTERFACE.page)
            add(ChatHeaderSettingsActivity.PAGE)
            add(Schemas.DIALOGS.page)
            add(DialogsMenuOrderActivity.PAGE)
            add(Schemas.FOLDERS.page)
            add(FeedExcludedChannelsSettingsActivity.PAGE)
            add(Schemas.BOTTOM_TABS.page)
            add(Schemas.SIDE_MENU.page)
            add(Schemas.PROFILE.page)
            add(Schemas.STYLE.page)
            add(Schemas.CLEANUP.page)
            add(Material3SettingsActivity.PAGE)
            add(DrawerMenuOrderActivity.PAGE)
            add(FontsSettingsActivity.PAGE)
            add(FontStackActivity.PAGE)
            add(Schemas.CHATS.page)
            add(MessageDesignSettingsActivity.PAGE)
            add(Schemas.CHAT_INPUT.page)
            add(Schemas.CHAT_GESTURES.page)
            add(Schemas.CHAT_FORWARDING.page)
            add(Schemas.FORWARD_PRO.page)
            add(Schemas.CHAT_REACTIONS_STICKERS.page)
            add(Schemas.CHAT_LINKS_SEARCH.page)
            add(Schemas.CHAT_FILTERS.page)
            add(Schemas.MEDIA.page)
            add(Schemas.MEDIA_PHOTOS_VIDEO.page)
            add(CameraSoundSettingsActivity.PAGE)
            add(Schemas.MEDIA_VOICE_MUSIC.page)
            add(Schemas.MEDIA_CALLS.page)
            add(Schemas.PRIVACY.page)
            add(GhostModeSettingsActivity.PAGE)
            add(AntiDeletionSettingsActivity.PAGE)
            add(Schemas.PRIVACY_SECURITY.page)
            add(Schemas.PRIVACY_ANONYMITY.page)
            add(Schemas.RESTRICTED.page)
            add(Schemas.AI_TRANSLATOR.page)
            add(TranslatorSettingsActivity.PAGE)
            add(AiSettingsActivity.PAGE)
            add(AiVoiceSettingsActivity.PAGE)
            add(AiEditorSettingsActivity.PAGE)
            add(AiSummarySettingsActivity.PAGE)
            add(Schemas.NOTIFICATIONS.page)
            add(Schemas.DOWNLOADS.page)
            add(Schemas.SYSTEM.page)
            add(BackupSettingsActivity.PAGE)
            add(Schemas.PERFORMANCE.page)
            // #if PLUGINS
            add(PluginsActivity.PAGE)
            // #endif
            add(PillStackSettingsActivity.PAGE)
            add(BookmarksManagerActivity.PAGE)
            add(WeatherLocationActivity.PAGE)
            add(RegexFilterSettingsActivity.PAGE)
            add(ParanoiaActivity.PAGE)
        }
    }

    private data class Target(val page: Page, val entry: Entry?)

    private val targetBySlug: Map<String, Target> by lazy {
        buildMap {
            for (page in pages) {
                fun add(slug: String, target: Target) {
                    require(slug.isNotBlank()) { "SearchRegistry: empty slug for '${page.slug}'" }
                    require(put(slug, target) == null) { "SearchRegistry: duplicate slug '$slug'" }
                }
                add(page.slug, Target(page, null))
                for (alias in page.aliases) add(alias, Target(page, null))
                for (entry in page.entries) {
                    add(entry.slug, Target(page, entry))
                    for (alias in entry.aliases) add(alias, Target(page, entry))
                }
            }
        }
    }

    fun verifySlugs() {
        targetBySlug
    }

    private val slugByItemId: Map<Int, String> by lazy {
        buildMap {
            for (page in pages) for (entry in page.entries) {
                if (entry.itemId != -1) putIfAbsent(entry.itemId, entry.slug)
            }
        }
    }

    // sergram: collected (auto-discovered) targets, populated lazily during settings search
    private val collectedTargets: MutableMap<String, Target> = mutableMapOf()
    private val collectedItemIdToSlug: MutableMap<Int, String> = mutableMapOf()

    fun deepLinkForItemId(itemId: Int): String? =
        (slugByItemId[itemId] ?: collectedItemIdToSlug[itemId])?.let { linkFor(it) }

    private fun linkFor(slug: String): String =
        if (InuConfig.SETTINGS_WEB_LINKS.value) "https://t.me/sergramSettings/$slug" else "tg://sergramSettings/$slug"

    private val builtResults = ArrayList<WeakReference<ProfileActivity.SearchAdapter.SearchResult>>()

    // sergram: open settings screens keep their search results, so rewrite the links when the toggle changes
    fun refreshLinks() {
        for (ref in builtResults) {
            val result = ref.get() ?: continue
            result.link = linkFor(result.link.substringAfter("Settings/"))
        }
    }

    @JvmStatic
    fun extendSearchArray(
        stock: Array<ProfileActivity.SearchAdapter.SearchResult>,
        f: BaseFragment,
    ): Array<ProfileActivity.SearchAdapter.SearchResult> {
        if (ParanoiaHelper.shouldHideSettings()) return stock
        val extra = ArrayList<ProfileActivity.SearchAdapter.SearchResult>()
        val rootTitle = LocaleController.getString(R.string.InuSettings)
        for (page in pages) {
            val pageTitle = LocaleController.getString(page.titleRes)
            val sectionTitle = if (page.parentTitleRes != 0) LocaleController.getString(page.parentTitleRes) else null
            val pageParent = if (sectionTitle != null) "$rootTitle → $sectionTitle" else rootTitle
            val parent = if (sectionTitle != null) "$rootTitle → $sectionTitle → $pageTitle" else "$rootTitle → $pageTitle"
            extra.add(
                ProfileActivity.SearchAdapter.SearchResult(
                    guidFor(page.slug),
                    pageTitle,
                    pageParent,
                    page.iconRes,
                ) { f.presentFragment(page.factory()) }.withLink(linkFor(page.slug))
            )
            for (entry in page.entries) {
                if (entry.visible?.invoke() == false) continue
                extra.add(
                    ProfileActivity.SearchAdapter.SearchResult(
                        guidFor(entry.slug),
                        LocaleController.getString(entry.titleRes),
                        parent,
                        page.iconRes,
                    ) {
                        f.presentFragment(page.factory().withHighlight(entry.itemId))
                    }.withLink(linkFor(entry.slug))
                )
            }
            if (page.autoCollect) {
                val collected = try {
                    page.factory().collectSearchEntries()
                } catch (t: Throwable) {
                    emptyList<UItem>()
                }
                val seenIds = page.entries.mapTo(HashSet()) { it.itemId }
                for (item in collected) {
                    val id = item.id
                    if (id <= 0 || id in seenIds) continue
                    val text = item.text?.toString()?.trim().orEmpty()
                    if (text.isEmpty()) continue
                    val slug = "${page.slug}--$id"
                    if (targetBySlug.containsKey(slug)) continue
                    seenIds.add(id)
                    val synthetic = Entry(slug, itemId = id)
                    collectedTargets[slug] = Target(page, synthetic)
                    collectedItemIdToSlug[id] = slug
                    extra.add(
                        ProfileActivity.SearchAdapter.SearchResult(
                            guidFor(slug),
                            text,
                            parent,
                            page.iconRes,
                        ) {
                            f.presentFragment(page.factory().withHighlight(id))
                        }.withLink(linkFor(slug))
                    )
                }
            }
        }
        builtResults.removeAll { it.get() == null }
        extra.mapTo(builtResults) { WeakReference(it) }
        return stock + extra.toTypedArray()
    }

    @JvmStatic
    fun tryHandleDeepLink(activity: LaunchActivity, intent: Intent?): Boolean {
        if (ParanoiaHelper.shouldHideSettings()) return false
        val uri = intent?.data ?: return false
        val web = uri.scheme == "https" || uri.scheme == "http"
        if (!web && uri.scheme != "tg") return false
        // sergram: match host and legacy {inu,entiny} segments case-insensitively while preserving trailing slug
        val segs = when {
            web -> {
                if (uri.host != "t.me" && uri.host != "telegram.me") return false
                val path = uri.pathSegments
                if (!path.firstOrNull().equals("sergramSettings", ignoreCase = true) &&
                    !path.firstOrNull().equals("entinySettings", ignoreCase = true)
                ) return false
                // sergram: a bare number is a post of the settings-link channel, leave it to telegram
                path.drop(1).takeIf { it.lastOrNull()?.all(Char::isDigit) == false } ?: return false
            }

            uri.host.equals("sergramSettings", ignoreCase = true) || uri.host.equals("entinySettings", ignoreCase = true) ||
            uri.host.equals("settings", ignoreCase = true) -> uri.pathSegments
            uri.host == null -> uri.schemeSpecificPart?.removePrefix("//")?.let { ssp ->
                when {
                    ssp.startsWith("sergramSettings/", ignoreCase = true) -> ssp.substring("sergramSettings/".length).split('/')
                    ssp.startsWith("entinySettings/", ignoreCase = true) -> ssp.substring("entinySettings/".length).split('/')
                    ssp.startsWith("settings/", ignoreCase = true) -> ssp.substring("settings/".length).split('/')
                    else -> null
                }
            } ?: return false

            else -> return false
        }
        when (segs.size) {
            1 -> {}
            2 -> if (!segs[0].equals("inu", ignoreCase = true) && !segs[0].equals("entiny", ignoreCase = true) &&
                !segs[0].equals("sergram", ignoreCase = true)
            ) return false
            else -> return false
        }
        val target = targetBySlug[segs.last()] ?: collectedTargets[segs.last()]
        // sergram: the passcode link is refused while the app is locked, stock keeps it and replays it after unlock
        if (target == null && segs.last() == PasscodeHelper.getSettingsKey()) return false
        if (target == null || target.entry?.visible?.invoke() == false) {
            BulletinFactory.global().createSimpleBulletin(R.raw.info, LocaleController.getString(R.string.InuSettingNotFound)).show()
            return true
        }
        val fragment = target.page.factory()
        target.entry?.let { fragment.withHighlight(it.itemId) }
        activity.actionBarLayout.presentFragment(fragment)
        return true
    }

    // sergram: set high bit to avoid collision with stock guid range (<1000)
    private fun guidFor(slug: String): Int = 0x10000000 or (slug.hashCode() and 0x00FFFFFF)
}
