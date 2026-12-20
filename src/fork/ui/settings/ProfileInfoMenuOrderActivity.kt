package com.sersegmd.sergram.ui.settings

import com.sersegmd.sergram.InuConfig
import com.sersegmd.sergram.helpers.menu.ProfileInfoMenuConfig
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R

class ProfileInfoMenuOrderActivity : MenuOrderActivity<ProfileInfoMenuConfig.Item>() {
    override val config get() = InuConfig.PROFILE_INFO_ROWS
    override val infoStringRes = R.string.InuProfileInfoRowsOrderInfo
    override val headerStringRes = R.string.InuProfileInfoRowsItems
    override val resetStringRes = R.string.InuProfileInfoRowsReset

    override fun getTitle(): CharSequence = LocaleController.getString(R.string.InuProfileInfoRowsOrder)
}
