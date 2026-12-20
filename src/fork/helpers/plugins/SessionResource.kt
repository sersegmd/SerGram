package com.sersegmd.sergram.helpers.plugins

interface SessionResource {
    /** on the plugin queue, before the engine closes */
    fun detach(session: PluginSession)
}
