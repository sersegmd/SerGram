package com.sersegmd.sergram.helpers.plugins.market

import android.content.Intent
import com.sersegmd.sergram.ui.settings.MarketActivity
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.SharedConfig
import org.telegram.ui.LaunchActivity

object MarketLinks {
    @JvmStatic
    fun tryHandleDeepLink(activity: LaunchActivity, intent: Intent?): Boolean {
        val uri = intent?.data ?: return false
        if (AndroidUtilities.needShowPasscode(true) || SharedConfig.isWaitingForPasscodeEnter) return false
        val slug = when (uri.scheme) {
            "tg" -> {
                val host = uri.host ?: return false
                // sergram: tg://entinyPlugins/<slug> is the legacy form and must keep resolving
                val known = host.equals("sergramPlugin", true) || host.equals("sergramPlugins", true) ||
                    host.equals("entinyPlugin", true) || host.equals("entinyPlugins", true)
                if (!known) return false
                uri.pathSegments.firstOrNull()
            }

            "http", "https" -> {
                if (uri.host != "t.me" && uri.host != "telegram.me") return false
                val segments = uri.pathSegments
                if (segments.size < 2 || !(segments[0].equals("sergramPlugins", true) || segments[0].equals("entinyPlugins", true))) return false
                segments[1]
            }

            else -> return false
        }
        if (slug.isNullOrEmpty()) return false
        activity.actionBarLayout.presentFragment(MarketActivity(slug))
        return true
    }
}
