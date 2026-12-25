package com.vimescchanger.im

import com.intellij.openapi.util.SystemInfo
import com.vimescchanger.im.jna.Imm32Ext
import com.vimescchanger.im.jna.NativeLibs
import com.vimescchanger.im.jna.WinLang
import com.vimescchanger.model.ImState
import com.vimescchanger.model.ImTarget
import com.vimescchanger.model.SwitchResult
import com.vimescchanger.util.VimEscLogger
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference

/**
 * Windows implementation for the built-in Microsoft Pinyin IME.
 *
 * We do NOT switch the keyboard layout (that replaces Pinyin with a plain
 * English layout) and we do NOT call ImmSetConversionStatus — both are
 * ineffective for a TSF IME hosted in an AWT app like the IDE. Confirmed by
 * the IMM read-back: ImmGetConversionStatus works (readOk=true) but
 * ImmSetConversionStatus returns false.
 *
 * Instead:
 *   - READ the current mode from our own process IMC (reliable here).
 *   - WRITE by injecting the IME's own Chinese/English toggle key once. This
 *     is the only method that reliably changes a TSF IME across components;
 *     the key is handled by the IME in the target's own context, so it does
 *     not depend on stale read-back values.
 *
 * We inject Ctrl+Space rather than the configured Shift key: Shift is a
 * temporary "hold to switch" that snaps back to Chinese on release (confirmed
 * by read-back: conv=401 Chinese keeps returning right after a Shift toggle),
 * whereas Ctrl+Space is a system-level hotkey that LOCKS the mode. Toggling is
 * a state flip, so we only inject when current != target.
 */
class WindowsInputMethodSwitcher : InputMethodSwitcher {
    @Volatile
    private var logicalState: ImState = ImState.UNKNOWN

    @Volatile
    private var lastRawRead: String = ""

    private val imm32: Imm32Ext get() = NativeLibs.imm32
    private val user32 get() = NativeLibs.user32

    override fun isSupported(): Boolean = SystemInfo.isWindows

    override fun current(): ImState = logicalState

    /** Live read from the window's own input context, bypassing the cached logical state. */
    override fun readCurrent(windowHandle: Long): ImState {
        return try {
            readStateAny(windowHandle)
        } catch (t: Throwable) {
            VimEscLogger.warn("readCurrent failed", t)
            ImState.UNKNOWN
        }
    }

    /**
     * Try several candidate windows and return the first successful IME read.
     * A transient window (popup / tool window) often has no IME context, so
     * relying on a single handle fails intermittently in Android Studio.
     */
    private fun readStateAny(preferredHandle: Long): ImState {
        val candidates = LinkedHashSet<Long>()
        if (preferredHandle != 0L) candidates.add(preferredHandle)
        user32.GetForegroundWindow()?.let { candidates.add(Pointer.nativeValue(it)) }
        for (handle in candidates) {
            val state = readState(Pointer.createConstant(handle))
            if (state != ImState.UNKNOWN) return state
        }
        return ImState.UNKNOWN
    }

    override fun switchTo(target: ImTarget, windowHandle: Long): SwitchResult {
        if (target == ImTarget.PREVIOUS) {
            return SwitchResult(true, logicalState, "previous is a no-op")
        }
        val handle = if (windowHandle != 0L) {
            windowHandle
        } else {
            val fg = user32.GetForegroundWindow()
            if (fg == null) return SwitchResult(false, logicalState, "no window handle")
            Pointer.nativeValue(fg)
        }
        return try {
            val desired = if (target == ImTarget.CHINESE) ImState.CHINESE else ImState.ENGLISH
            val observed = readStateAny(handle)

            // Toggle is a flip: inject only when we are not already at target.
            // Fall back to the logical state when the IMM read is unknown.
            val current = if (observed != ImState.UNKNOWN) observed else logicalState
            VimEscLogger.info(
                "switchTo($target): handle=$handle observed=$observed logical=$logicalState current=$current desired=$desired"
            )
            if (current == desired) {
                logicalState = desired
                VimEscLogger.info("switchTo($target): already $desired, no toggle")
                return SwitchResult(true, desired, "already")
            }

            injectToggleKey()
            logicalState = desired
            VimEscLogger.info(
                "switchTo($target): observed=$observed -> injected Ctrl+Space, now $desired"
            )
            SwitchResult(true, desired, "toggled")
        } catch (t: Throwable) {
            VimEscLogger.warn("switchTo($target) failed", t)
            SwitchResult(false, logicalState, t.message ?: "error")
        }
    }

    /** Read the IME mode from the editor window's own input context. */
    private fun readState(hwnd: Pointer): ImState {
        val himc = imm32.ImmGetContext(hwnd) ?: return ImState.UNKNOWN
        try {
            val conv = IntByReference()
            val sent = IntByReference()
            if (!imm32.ImmGetConversionStatus(himc, conv, sent)) return ImState.UNKNOWN
            val opened = imm32.ImmGetOpenStatus(himc)
            val raw = "${conv.value.toString(16)}/$opened"
            if (raw != lastRawRead) {
                lastRawRead = raw
                VimEscLogger.info("readState: conv=${conv.value.toString(16)} open=$opened")
            }
            return when {
                !opened -> ImState.ENGLISH
                (conv.value and WinLang.IME_CMODE_NATIVE) != 0 -> ImState.CHINESE
                else -> ImState.ENGLISH
            }
        } finally {
            imm32.ImmReleaseContext(hwnd, himc)
        }
    }

    /**
     * Inject Ctrl+Space - Microsoft Pinyin's system-level Chinese/English
     * toggle. Unlike the Shift key (which is a temporary "hold to switch"
     * and snaps back on release), Ctrl+Space LOCKS the mode. As a TSF IME
     * hotkey it is consumed by the IME before the app sees it, so it does not
     * trigger the IDE's Ctrl+Space code-completion.
     */
    private fun injectToggleKey() {
        val ctrl = 0x11.toByte()   // VK_CONTROL
        val space = 0x20.toByte() // VK_SPACE
        user32.keybd_event(ctrl, 0.toByte(), 0, null)
        user32.keybd_event(space, 0.toByte(), 0, null)
        user32.keybd_event(space, 0.toByte(), KEYEVENTF_KEYUP, null)
        user32.keybd_event(ctrl, 0.toByte(), KEYEVENTF_KEYUP, null)
    }

    override fun restore() {
        // Toggling is symmetric; we don't force a mode at the OS level when the
        // app loses focus. Just forget the cached logical state.
        logicalState = ImState.UNKNOWN
    }

    private companion object {
        const val KEYEVENTF_KEYUP = 0x0002
    }
}
