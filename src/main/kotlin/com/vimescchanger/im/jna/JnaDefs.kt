package com.vimescchanger.im.jna

import com.intellij.openapi.editor.Editor
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.WString
import com.sun.jna.win32.W32APIOptions
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import java.awt.Component
import java.awt.Window
import java.awt.KeyboardFocusManager
import javax.swing.SwingUtilities

/** Win32 constants and HKL helpers. Pure functions here are unit-testable. */
object WinLang {
    const val LANG_ENGLISH_US = 0x0409
    const val LANG_CHINESE_PR = 0x0804
    const val PRIMARY_ENGLISH = 0x0009
    const val PRIMARY_CHINESE = 0x0004

    const val WM_INPUTLANGCHANGEREQUEST = 0x0050
    const val KLF_ACTIVATE = 0x00000001

    // IME conversion modes (IME_CMODE_*). The native (Chinese) bit is what
    // distinguishes Pinyin's Chinese mode (1) from English/alphanumeric (0).
    const val IME_CMODE_ALPHANUMERIC = 0x0000
    const val IME_CMODE_NATIVE = 0x0001

    /** Low 16 bits of an HKL = LANGID. */
    fun langId(hkl: Pointer): Int = (Pointer.nativeValue(hkl) and 0xFFFFL).toInt()

    fun langId(value: Long): Int = (value and 0xFFFFL).toInt()

    /** Low 10 bits of a LANGID = primary language id. */
    fun primaryLangId(hkl: Pointer): Int = langId(hkl) and 0x03FF

    fun primaryLangId(value: Long): Int = langId(value) and 0x03FF

    fun isEnglish(hkl: Pointer): Boolean = isEnglish(langId(hkl))

    fun isEnglish(langId: Int): Boolean =
        langId == LANG_ENGLISH_US || (langId and 0x03FF) == PRIMARY_ENGLISH

    fun isChinese(hkl: Pointer): Boolean = isChinese(langId(hkl))

    fun isChinese(langId: Int): Boolean =
        langId == LANG_CHINESE_PR || (langId and 0x03FF) == PRIMARY_CHINESE
}

/** Minimal user32 surface needed for layout switching. */
interface User32Ext : StdCallLibrary {
    fun GetKeyboardLayoutList(nBuff: Int, lpList: Array<Pointer?>?): Int
    fun GetForegroundWindow(): Pointer?
    fun GetWindowThreadProcessId(hWnd: Pointer?, pid: IntByReference?): Int
    fun GetKeyboardLayout(idThread: Int): Pointer?
    fun LoadKeyboardLayoutW(pwszKLID: WString, flags: Int): Pointer?
    fun ActivateKeyboardLayout(hkl: Pointer?, flags: Int): Pointer?
    fun PostMessage(hWnd: Pointer?, Msg: Int, wParam: Pointer?, lParam: Pointer?): Boolean
    fun keybd_event(bVk: Byte, bScan: Byte, dwFlags: Int, dwExtraInfo: Pointer?)
}

/** IMM32 surface used to read and set the IME conversion mode. */
interface Imm32Ext : StdCallLibrary {
    fun ImmGetContext(hWnd: Pointer?): Pointer?
    fun ImmReleaseContext(hWnd: Pointer?, hIMC: Pointer?): Boolean
    fun ImmGetDefaultIMEWnd(hWnd: Pointer?): Pointer?
    fun ImmGetOpenStatus(hIMC: Pointer?): Boolean
    fun ImmSetOpenStatus(hIMC: Pointer?, open: Boolean): Boolean
    fun ImmGetConversionStatus(hIMC: Pointer?, conversion: IntByReference, sentence: IntByReference): Boolean
    fun ImmSetConversionStatus(hIMC: Pointer?, conversion: Int, sentence: Int): Boolean
}

/** Lazily loaded native libraries so non-Windows platforms never touch them. */
object NativeLibs {
    val user32: User32Ext by lazy {
        JnaBootstrap.ensure()
        Native.load("user32", User32Ext::class.java, W32APIOptions.DEFAULT_OPTIONS)
    }
    val imm32: Imm32Ext by lazy {
        JnaBootstrap.ensure()
        Native.load("imm32", Imm32Ext::class.java, W32APIOptions.DEFAULT_OPTIONS)
    }
}

/** Resolves the top-level native window handle for an editor (call on EDT). */
object WinWindowHandle {
    fun of(editor: Editor): Long = ofComponent(editor.contentComponent)

    /**
     * Handle of the window owning the currently focused component (call on EDT).
     *
     * More reliable than GetForegroundWindow(): in Android Studio the foreground
     * window can be a tool window / emulator / splash while the IME context that
     * matters is the one attached to the focused Swing component.
     */
    fun ofFocusedComponent(): Long {
        val focus: Component = KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner
            ?: return 0L
        return ofComponent(focus)
    }

    private fun ofComponent(component: Component): Long {
        val window: Window = SwingUtilities.getWindowAncestor(component) ?: return 0L
        JnaBootstrap.ensure()
        return Pointer.nativeValue(Native.getComponentPointer(window))
    }
}
