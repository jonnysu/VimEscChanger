package com.vimescchanger.core

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.vimescchanger.im.Switchers
import com.vimescchanger.model.ImTarget
import com.vimescchanger.settings.VimEscSettings
import com.vimescchanger.util.VimEscLogger

/**
 * Orchestrates input-method switching.
 *
 * The plugin is intentionally minimal: it does NOT switch based on caret
 * context. The single behavior is [onEscape] - when the user leaves Vim insert
 * mode with ESC, force the IME to English so normal-mode commands are typed as
 * Latin letters. Other listeners are kept as no-ops for compatibility.
 */
object VimEscCoordinator {
    private val settings get() = VimEscSettings.getInstance().state
    private val switcher by lazy { Switchers.create() }

    /** Called on ESC: ensure the IME is in English (no-op if already English). */
    fun onEscape() {
        if (!settings.enabled) return
        val result = switcher.switchTo(ImTarget.ENGLISH, 0L)
        VimEscLogger.info(
            "onEscape -> ENGLISH ok=${result.ok} observed=${result.observed} detail=${result.detail}"
        )
    }

    // ---- Intentionally disabled: automatic context-based switching ----

    fun onCaretMoved(editor: Editor) = Unit

    fun onFocusChanged(project: Project, editor: Editor?) = Unit

    fun onToolWindowStateChanged(project: Project) = Unit

    fun onApplicationActivated() = Unit

    fun onApplicationDeactivated() = Unit

    fun onSettingsChanged() {
        VimEscLogger.debugEnabled = settings.debugLogging
    }
}
