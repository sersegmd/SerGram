package com.sersegmd.sergram.helpers.chat

import com.sersegmd.sergram.InuConfig
import org.telegram.tgnet.TLRPC

// sergram: separator appended after an inserted @mention; empty config = stock space; bots are opt-in.
object MentionHelper {

    @JvmStatic
    fun separator(user: TLRPC.User?): String {
        var sep = InuConfig.MENTION_SEPARATOR.value
        if (user != null && user.bot && !InuConfig.MENTION_SEPARATOR_FOR_BOTS.value) return " "
        if (sep.isEmpty()) return " "
        if (!sep.endsWith(" ")) sep += " "
        return sep
    }
}
