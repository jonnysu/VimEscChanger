package com.vimescchanger.im

import com.intellij.openapi.util.SystemInfo
import com.vimescchanger.model.ImState
import com.vimescchanger.model.ImTarget
import com.vimescchanger.model.SwitchResult

/** Platform abstraction for reading and changing the OS input method. */
interface InputMethodSwitcher {
    fun isSupported(): Boolean
    fun current(): ImState
    /** Read the live OS IME state from the given window handle (call on EDT). */
    fun readCurrent(windowHandle: Long): ImState
    fun switchTo(target: ImTarget, windowHandle: Long): SwitchResult
    fun restore()
}

/** Selects the implementation for the current OS. */
object Switchers {
    @JvmStatic
    fun create(): InputMethodSwitcher =
        if (SystemInfo.isWindows) WindowsInputMethodSwitcher() else NoOpInputMethodSwitcher()
}
