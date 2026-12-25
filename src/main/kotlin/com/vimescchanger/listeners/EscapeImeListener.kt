package com.vimescchanger.listeners

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.vimescchanger.core.VimEscCoordinator
import java.awt.KeyEventDispatcher
import java.awt.KeyboardFocusManager
import java.awt.event.KeyEvent

/**
 * Application-level listener that forces the IME to English when ESC is
 * pressed, i.e. when a Vim user leaves insert mode. Implemented as an AWT
 * KeyEventDispatcher so it works regardless of IdeaVIM being installed and
 * without consuming the event (IdeaVIM/IDE still handle ESC normally).
 */
@Service(Service.Level.APP)
class EscapeImeListener : Disposable {
    private val dispatcher = KeyEventDispatcher { e ->
        // Do not require !e.isConsumed: IdeaVIM / the IDE may mark ESC as
        // consumed before it reaches this dispatcher. switchTo() is a no-op
        // when the IME is already English, so reacting to a consumed ESC is safe.
        if (e.id == KeyEvent.KEY_PRESSED && e.keyCode == KeyEvent.VK_ESCAPE) {
            VimEscCoordinator.onEscape()
        }
        // Never consume: let the event continue to IdeaVIM / the IDE.
        false
    }

    init {
        KeyboardFocusManager.getCurrentKeyboardFocusManager()
            .addKeyEventDispatcher(dispatcher)
    }

    override fun dispose() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager()
            .removeKeyEventDispatcher(dispatcher)
    }

    companion object {
        @JvmStatic
        fun getInstance(): EscapeImeListener =
            ApplicationManager.getApplication().getService(EscapeImeListener::class.java)
    }
}
