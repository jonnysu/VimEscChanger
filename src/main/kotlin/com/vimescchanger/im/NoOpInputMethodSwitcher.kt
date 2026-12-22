package com.vimescchanger.im

import com.vimescchanger.model.ImState
import com.vimescchanger.model.ImTarget
import com.vimescchanger.model.SwitchResult
import com.vimescchanger.util.VimEscLogger

/** Fallback for macOS/Linux, where no reliable JVM-level switch exists in v1. */
class NoOpInputMethodSwitcher : InputMethodSwitcher {
    override fun isSupported(): Boolean = false

    override fun current(): ImState = ImState.UNKNOWN

    override fun readCurrent(windowHandle: Long): ImState = ImState.UNKNOWN

    override fun switchTo(target: ImTarget, windowHandle: Long): SwitchResult {
        VimEscLogger.debug("No-op switcher: $target ignored")
        return SwitchResult(false, ImState.UNKNOWN, "unsupported platform")
    }

    override fun restore() = Unit
}
