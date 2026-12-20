package com.sersegmd.sergram.ui.settings

import com.sersegmd.sergram.InuConfig
import com.sersegmd.sergram.helpers.menu.MenuOrderEntry
import com.sersegmd.sergram.helpers.menu.ProfileMenuConfig
import com.sersegmd.sergram.helpers.menu.ProfileRow
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R

class ProfileSettingsMenuOrderActivity : MenuOrderActivity<ProfileRow>() {
    override val config get() = InuConfig.PROFILE_SETTINGS_ROWS
    override val infoStringRes = R.string.InuProfileSettingsRowsOrderInfo
    override val headerStringRes = R.string.InuProfileSettingsRowsItems
    override val resetStringRes = R.string.InuProfileSettingsRowsReset

    override fun rowVisible(entry: MenuOrderEntry<ProfileRow>): Boolean = when (entry.item) {
        ProfileMenuConfig.Item.ROUND_VIDEO,
        ProfileMenuConfig.Item.AUDIO_RECORDER,
        ProfileMenuConfig.Item.HEADER_SETTINGS -> false
        else -> true
    }

    override fun getTitle(): CharSequence = LocaleController.getString(R.string.InuProfileSettingsRowsOrder)
}
