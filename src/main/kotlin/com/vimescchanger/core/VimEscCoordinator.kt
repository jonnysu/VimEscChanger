package com.vimescchanger.core

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectManager
import com.vimescchanger.im.Switchers
import com.vimescchanger.im.jna.WinWindowHandle
import com.vimescchanger.indicators.CaretIndicator
import com.vimescchanger.indicators.IndicatorUpdater
import com.vimescchanger.listeners.CaretColorPollingService
import com.vimescchanger.model.ImState
import com.vimescchanger.model.ImTarget
import com.vimescchanger.settings.VimEscSettings
import com.vimescchanger.util.VimEscLogger

/**
 * Orchestrates input-method switching and the input-method indicators.
 *
 * Core behavior: on ESC (Vim leaving insert mode) force the IME to English so
 * normal-mode commands are typed as Latin letters. Caret color / status bar
 * are kept live by [CaretColorPollingService], which polls the OS IME mode;
 * [onCaretMoved] additionally refreshes immediately on typing.
 */
object VimEscCoordinator {
    private val settings get() = VimEscSettings.getInstance().state
    private val switcher by lazy { Switchers.create() }

    /** Called on ESC: ensure the IME is in English (no-op if already English). */
    fun onEscape() {
        if (!settings.enabled) return
        // Do NOT use KeyboardFocusManager.focusOwner here: on ESC, IdeaVim/IDE may
        // be closing a popup or moving focus, so the focus owner's window can be a
        // transient JWindow with no IME context, which makes the read fail and the
        // switch think it is already English. GetForegroundWindow() is the IDE main
        // window and has the live IME context (see WindowsInputMethodSwitcher).
        val result = switcher.switchTo(ImTarget.ENGLISH, 0L)
        VimEscLogger.info(
            "onEscape -> ENGLISH ok=${result.ok} observed=${result.observed} detail=${result.detail}"
        )
        if (result.ok) {
            CaretColorPollingService.getInstance().noteState(ImState.ENGLISH)
            updateAllProjects(ImState.ENGLISH)
        }
    }

    /** Immediate refresh on typing; periodic polling handles keystroke-free toggles. */
    fun onCaretMoved(editor: Editor) {
        if (!settings.enabled || !settings.showCaretColor) return
        val project = editor.project ?: return
        if (project.isDisposed || editor.isDisposed) return
        val state = switcher.readCurrent(WinWindowHandle.of(editor))
        if (state == ImState.UNKNOWN) return
        CaretColorPollingService.getInstance().noteState(state)
        IndicatorUpdater.update(project, state)
    }

    fun onSettingsChanged() {
        VimEscLogger.debugEnabled = settings.debugLogging
        if (!settings.showCaretColor) {
            ProjectManager.getInstance().openProjects
                .filter { !it.isDisposed }
                .forEach { project ->
                    FileEditorManager.getInstance(project).allEditors
                        .filterIsInstance<TextEditor>()
                        .forEach { CaretIndicator.clear(it.editor) }
                }
        }
    }

    private fun updateAllProjects(state: ImState) {
        if (!settings.showCaretColor) return
        ProjectManager.getInstance().openProjects
            .filter { !it.isDisposed }
            .forEach { IndicatorUpdater.update(it, state) }
    }

    // ---- Intentionally disabled: automatic context-based switching ----

    fun onFocusChanged(project: Project, editor: Editor?) = Unit

    fun onToolWindowStateChanged(project: Project) = Unit

    fun onApplicationActivated() = Unit

    fun onApplicationDeactivated() = Unit
}
