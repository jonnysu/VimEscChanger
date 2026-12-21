package com.vimescchanger.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.ToggleAction
import com.vimescchanger.core.VimEscCoordinator
import com.vimescchanger.settings.VimEscSettings

/** Enables/disables automatic switching; stores state in the settings service. */
class ToggleVimEscAction : ToggleAction() {
    private val settings get() = VimEscSettings.getInstance()

    override fun isSelected(e: AnActionEvent): Boolean = settings.state.enabled

    override fun setSelected(e: AnActionEvent, selected: Boolean) {
        val state = settings.state.copyState()
        state.enabled = selected
        settings.replaceState(state)
        VimEscCoordinator.onSettingsChanged()
    }

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT
}
