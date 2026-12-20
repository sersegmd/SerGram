package com.sersegmd.sergram.ui.settings

import android.view.View
import com.sersegmd.sergram.helpers.InuUtils
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.messenger.browser.Browser
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter

class DonateActivity : SettingsPageActivity() {

    private class Method(val icon: Int, val title: String, val value: String, val url: String? = null) {
        val id = InuUtils.generateId()
        val shown get() = if (url != null || value.length <= 26) value else value.take(12) + "…" + value.takeLast(10)
    }

    private val telegram = listOf(
        Method(R.drawable.entiny_send, str(R.string.InuDonateDirect), "@SeerGram · t.me/SeerGram", CHANNEL),
        Method(R.drawable.entiny_telegram, "CryptoBot", "t.me/send", CRYPTO_BOT),
    )

    override fun getTitle(): CharSequence = str(R.string.InuDonateSheetTitle)

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asShadow(str(R.string.InuDonateSheetInfo)))
        items.add(UItem.asHeader(str(R.string.InuDonateSectionCrypto)))
        telegram.forEach { items.add(mkTwoLineEntry(it.id, it.icon, it.title, it.shown)) }
        items.add(UItem.asShadow(str(R.string.InuDonateThanks)))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        val method = telegram.firstOrNull { it.id == item.id } ?: return
        if (method.url != null) {
            Browser.openUrl(context ?: return, method.url)
        } else {
            AndroidUtilities.addToClipboard(method.value.replace(" ", ""))
            BulletinFactory.of(this).createCopyBulletin(str(R.string.InuDonateCopied)).show()
        }
    }

    private fun str(res: Int) = LocaleController.getString(res)

    companion object {
        private const val CHANNEL = "https://t.me/SeerGram"
        private const val CRYPTO_BOT = "https://t.me/send"
    }
}
