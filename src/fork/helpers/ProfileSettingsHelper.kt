package com.sersegmd.sergram.helpers

import com.sersegmd.sergram.InuConfig
import com.sersegmd.sergram.helpers.menu.ProfileInfoMenuConfig
import com.sersegmd.sergram.helpers.menu.ProfileMenuConfig
import com.sersegmd.sergram.helpers.menu.ProfileRow
import com.sersegmd.sergram.helpers.menu.ProfileRowRegistry
import com.sersegmd.sergram.helpers.menu.reorderByMenu
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter

object ProfileSettingsHelper {

    private const val MONEY_ROW_ID = 25

    // sergram: rows without a built-in entry are registered on the fly so new stock rows become orderable
    private fun classify(item: UItem, customized: Boolean): ProfileRow? {
        if (item.id == MONEY_ROW_ID && !customized) return null
        ProfileMenuConfig.Item.forSettingsId(item.id)?.let { return it }
        if (item.id == 0 || item.text.isNullOrEmpty()) return null
        val row = try {
            ProfileRowRegistry.discover(item.id, item.text, item.iconResId)
        } catch (e: Throwable) {
            android.util.Log.d("ProfileSettings", "discover failed", e)
            return null
        }
        return if (customized) row else null
    }

    // sergram: stock section of a row: 0 inugram, 1 main, 2 premium, 3 help, 4 experimental; -1 unknown
    private fun stockGroupOf(item: UItem): Int = when (item.id) {
        99 -> 0
        in 1..3, in 5..10 -> 1
        in 11..13, 15, 16, MONEY_ROW_ID -> 2
        17, 18, 19, 23 -> 3
        24, 26, 27 -> 4
        else -> -1
    }

    private fun inheritedGroups(rows: List<UItem>): Map<Int, Int> {
        val groups = HashMap<Int, Int>()
        var last = -1
        for (row in rows) {
            val group = stockGroupOf(row)
            if (group >= 0) {
                last = group
            } else if (last >= 0) {
                groups[row.id] = last
            }
        }
        return groups
    }

    @JvmStatic
    fun reorder(items: MutableList<UItem>, from: Int) {
        if (from < 0 || from >= items.size) return
        val rows = ArrayList<UItem>(items.size - from)
        for (i in from until items.size) {
            val it = items[i]
            if (it.viewType != UniversalAdapter.VIEW_TYPE_SHADOW && it.viewType != UniversalAdapter.VIEW_TYPE_HEADER)
                rows.add(it)
        }
        val customized = InuConfig.PROFILE_SETTINGS_ROWS.isCustomized()
        val inherited = inheritedGroups(rows)
        fun groupOf(item: UItem): Int = stockGroupOf(item).takeIf { it >= 0 } ?: inherited[item.id] ?: -1
        val ordered = reorderByMenu(rows, InuConfig.PROFILE_SETTINGS_ROWS.value) { classify(it, customized) }
        val rebuilt = ArrayList<UItem>(ordered.size + 4)
        var lastGroup = -2
        for (row in ordered) {
            val group = groupOf(row)
            if (lastGroup != -1 && group != lastGroup) {
                if (rebuilt.isNotEmpty() && group != -1) rebuilt.add(UItem.asShadow(null))
                if (group == 3) rebuilt.add(UItem.asHeader(LocaleController.getString(R.string.SettingsHelp)))
                if (group == 4) rebuilt.add(UItem.asHeader(LocaleController.getString(R.string.SettingsExperimental)))
            }
            rebuilt.add(row)
            lastGroup = group
        }
        if (lastGroup >= 0 && rebuilt.last().viewType != UniversalAdapter.VIEW_TYPE_SHADOW) {
            rebuilt.add(UItem.asShadow(null))
        }
        items.subList(from, items.size).clear()
        items.addAll(rebuilt)
    }

    @JvmStatic
    fun orderedEnabledInfoRows(unavailable: Set<ProfileInfoMenuConfig.Item>): List<ProfileInfoMenuConfig.Item> =
        InuConfig.PROFILE_INFO_ROWS.value
            .filter { it.enabled && it.item !in unavailable }
            .map { it.item }
}
