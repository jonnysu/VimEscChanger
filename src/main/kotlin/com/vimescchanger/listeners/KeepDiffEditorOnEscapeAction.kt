package com.vimescchanger.listeners

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.OverridingAction
import com.intellij.openapi.project.DumbAwareAction
import com.vimescchanger.settings.VimEscSettings
import com.vimescchanger.util.VimEscLogger

/**
 * Prevents ESC from closing Git diff / compare editors.
 *
 * IDEA binds ESC to "CloseDiffEditor" (and registers that action's shortcut on
 * diff editor components, including Git diff previews). Wrapping the action
 * instead of consuming the AWT key event keeps IdeaVim's own ESC handling
 * (leaving insert mode) and the IME switch working as before.
 */
class KeepDiffEditorOnEscapeAction(private val delegate: AnAction) : DumbAwareAction(), OverridingAction {

    init {
        templatePresentation.copyFrom(delegate.templatePresentation)
    }

    private fun shouldKeepOpen(): Boolean =
        VimEscSettings.getInstance().state.keepDiffEditorOnEscape

    override fun getActionUpdateThread(): ActionUpdateThread = delegate.actionUpdateThread

    override fun update(e: AnActionEvent) {
        if (shouldKeepOpen()) {
            e.presentation.isEnabled = false
            return
        }
        delegate.update(e)
    }

    override fun actionPerformed(e: AnActionEvent) {
        if (shouldKeepOpen()) return
        delegate.actionPerformed(e)
    }

    companion object {
        private const val CLOSE_DIFF_EDITOR_ACTION_ID = "CloseDiffEditor"

        @Synchronized
        fun install() {
            val actionManager = ActionManager.getInstance()
            val current = actionManager.getAction(CLOSE_DIFF_EDITOR_ACTION_ID)
            if (current is KeepDiffEditorOnEscapeAction) return
            if (current == null) {
                VimEscLogger.warn("$CLOSE_DIFF_EDITOR_ACTION_ID action not found, skip install")
                return
            }
            actionManager.replaceAction(CLOSE_DIFF_EDITOR_ACTION_ID, KeepDiffEditorOnEscapeAction(current))
            VimEscLogger.info("Installed KeepDiffEditorOnEscapeAction")
        }
    }
}
