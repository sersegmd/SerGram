package com.sersegmd.sergram.helpers.plugins

internal fun pythonProviderAvailable() = true

internal fun resolvePythonClass(name: String): Class<*> = Class.forName(name)
