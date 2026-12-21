package com.vimescchanger.listeners

import com.intellij.ide.IdeEventQueue
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.vimescchanger.settings.VimEscSettings
import java.awt.Component
import java.awt.EventQueue
import java.awt.KeyEventDispatcher
import java.awt.KeyboardFocusManager
import java.awt.event.KeyEvent

/**
 * Vim-style j/k navigation inside IntelliJ popups, e.g. the File Structure
 * popup opened with Ctrl+F12.
 *
 * Popups reserve typed letters for speed search, so a plain 'j'/'k' can never
 * reach the list as a navigation key. This listener intercepts those two keys
 * at the AWT level *only while a popup is showing*, consumes them, and
 * re-dispatches a synthetic Down/Up key event so the popup moves its selection
 * exactly as if the arrow key had been pressed.
 *
 * Outside popups the event is never consumed, so normal typing and IdeaVim
 * normal-mode commands keep working unchanged.
 */
@Service(Service.Level.APP)
class PopupVimNavigationListener : Disposable {

    private val dispatcher = KeyEventDispatcher { e ->
        if (isEnabled() && isPopupShowing() && isPlainJK(e)) {
            when (e.id) {
                KeyEvent.KEY_PRESSED -> {
                    e.consume()
                    val targetKey = if (e.keyCode == KeyEvent.VK_J) KeyEvent.VK_DOWN else KeyEvent.VK_UP
                    redispatchAs(e, targetKey)
                    true
                }
                // Consuming KEY_PRESSED alone does not stop KEY_TYPED from being
                // delivered, so swallow it too to keep the letter out of the search field.
                KeyEvent.KEY_TYPED -> {
                    e.consume()
                    true
                }
                else -> false
            }
        } else {
            false
        }
    }

    init {
        KeyboardFocusManager.getCurrentKeyboardFocusManager()
            .addKeyEventDispatcher(dispatcher)
    }

    override fun dispose() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager()
            .removeKeyEventDispatcher(dispatcher)
    }

    private fun isEnabled(): Boolean =
        VimEscSettings.getInstance().state.popupVimNavigation

    private fun isPopupShowing(): Boolean = IdeEventQueue.getInstance().isPopupActive

    private fun isPlainJK(e: KeyEvent): Boolean {
        if (e.isAltDown || e.isControlDown || e.isMetaDown || e.isShiftDown) return false
        return when (e.id) {
            KeyEvent.KEY_PRESSED -> e.keyCode == KeyEvent.VK_J || e.keyCode == KeyEvent.VK_K
            KeyEvent.KEY_TYPED -> e.keyChar == 'j' || e.keyChar == 'k'
            else -> false
        }
    }

    /** Re-dispatch an arrow key so the popup's own list/tree navigation handles it. */
    private fun redispatchAs(source: KeyEvent, targetKeyCode: Int) {
        val target: Component = source.component
            ?: KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner
            ?: return
        val navEvent = KeyEvent(
            target,
            KeyEvent.KEY_PRESSED,
            source.`when`,
            source.modifiersEx,
            targetKeyCode,
            KeyEvent.CHAR_UNDEFINED,
            KeyEvent.KEY_LOCATION_STANDARD
        )
        // Dispatch asynchronously to avoid re-entering the dispatcher while the
        // original event is still being processed.
        EventQueue.invokeLater { target.dispatchEvent(navEvent) }
    }

    companion object {
        @JvmStatic
        fun getInstance(): PopupVimNavigationListener =
            ApplicationManager.getApplication().getService(PopupVimNavigationListener::class.java)
    }
}
