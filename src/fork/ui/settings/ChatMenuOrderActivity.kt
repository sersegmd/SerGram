package com.sersegmd.sergram.ui.settings

import com.sersegmd.sergram.InuConfig
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import com.sersegmd.sergram.helpers.menu.ChatMenuConfig
import com.sersegmd.sergram.helpers.menu.MenuOrderEntry
// #if PLUGINS
import com.sersegmd.sergram.helpers.plugins.ui.PluginActions
// #endif
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R

class ChatMenuOrderActivity : MenuOrderActivity<ChatMenuConfig.Item>() {
    override val config get() = InuConfig.CHAT_MENU_ITEMS
    override val infoStringRes = R.string.InuChatMenuOrderInfo
    override val headerStringRes = R.string.InuChatMenuItems
    override val resetStringRes = R.string.InuChatMenuReset
    // #if PLUGINS
    override val pluginActionKind = PluginActions.KIND_CHAT
    // #endif

    override fun getTitle(): CharSequence = LocaleController.getString(R.string.InuChatMenuOrder)

    override fun mainRowVisible(entry: MenuOrderEntry<ChatMenuConfig.Item>): Boolean =
        super.mainRowVisible(entry) && !entry.item.isSergramMenuItem

    override fun isToggleable(item: ChatMenuConfig.Item): Boolean =
        item != ChatMenuConfig.Item.SERGRAM_MENU

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        fillMainSection(items, adapter)
        items.add(UItem.asShadow(null))
        items.add(UItem.asHeader(LocaleController.getString(R.string.InuChatMenuEntinyGram)))
        val groupedEntries = entries.filter {
            !it.bottom && rowVisible(it) && isAvailable(it.item) && it.item.isSergramMenuItem
        }
        openReorderSection(adapter, toBottom = false) { reordered -> reorderSergramItems(reordered) }
        for (entry in groupedEntries) items.add(buildRow(entry))
        adapter.reorderSectionEnd()
        // #if PLUGINS
        fillPluginSection(items, adapter)
        // #endif
        fillDiscoveredSection(items)
        fillResetSection(items, adapter)
    }

    private fun reorderSergramItems(items: List<UItem>) {
        val reordered = items.mapNotNull { it.`object` as? ChatMenuConfig.Item }
        val byItem = entries.associateBy { it.item }
        val reorderedEntries = reordered.mapNotNull(byItem::get)
        val visible = entries.filter {
            !it.bottom && rowVisible(it) && isAvailable(it.item) && it.item.isSergramMenuItem
        }
        if (reorderedEntries.size != visible.size) return
        val next = reorderedEntries.iterator()
        entries = entries.map { if (it in visible) next.next() else it }.toMutableList()
        config.value = entries
    }

}
