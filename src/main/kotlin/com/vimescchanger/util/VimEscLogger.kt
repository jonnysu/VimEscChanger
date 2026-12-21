package com.vimescchanger.util

import com.intellij.openapi.diagnostic.Logger

/** Thin logger that gates verbose messages behind the debug setting. */
object VimEscLogger {
    private val LOG = Logger.getInstance("vimEscChanger")

    @Volatile
    var debugEnabled: Boolean = false

    fun debug(message: String) {
        if (debugEnabled) LOG.info("[vimEscChanger] $message")
    }

    fun info(message: String) {
        LOG.info("[vimEscChanger] $message")
    }

    fun warn(message: String, throwable: Throwable? = null) {
        if (throwable != null) LOG.warn("[vimEscChanger] $message", throwable)
        else LOG.warn("[vimEscChanger] $message")
    }
}
