package com.sersegmd.sergram.helpers.chat

import com.sersegmd.sergram.InuConfig
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment

object BotCommandConfirm {
    private var confirmed = false

    @JvmStatic
    fun intercept(fragment: BaseFragment?, command: String, proceed: Runnable): Boolean {
        if (confirmed || !InuConfig.CONFIRM_BOT_COMMANDS.value) return false
        val context = fragment?.parentActivity ?: return false
        fragment.showDialog(
            AlertDialog.Builder(context, fragment.resourceProvider)
                .setTitle(LocaleController.getString(R.string.InuConfirmBotCommands))
                .setMessage(command)
                .setPositiveButton(LocaleController.getString(R.string.Send)) { _, _ ->
                    confirmed = true
                    try {
                        proceed.run()
                    } finally {
                        confirmed = false
                    }
                }
                .setNegativeButton(LocaleController.getString(R.string.Cancel), null)
                .create()
        )
        return true
    }
}
