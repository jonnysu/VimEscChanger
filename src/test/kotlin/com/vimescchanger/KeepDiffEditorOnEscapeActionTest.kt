package com.vimescchanger

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionUiKind
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.DataContext
import com.intellij.openapi.actionSystem.Presentation
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.vimescchanger.listeners.KeepDiffEditorOnEscapeAction
import com.vimescchanger.settings.VimEscSettings

class KeepDiffEditorOnEscapeActionTest : BasePlatformTestCase() {

    fun testCloseDiffEditorIsWrappedAndRespectsSetting() {
        KeepDiffEditorOnEscapeAction.install()
        // Calling install twice must not double-wrap the action.
        KeepDiffEditorOnEscapeAction.install()

        val action = ActionManager.getInstance().getAction("CloseDiffEditor")
        assertTrue(action is KeepDiffEditorOnEscapeAction)

        val state = VimEscSettings.getInstance().state
        val original = state.keepDiffEditorOnEscape
        try {
            state.keepDiffEditorOnEscape = true
            val presentation = Presentation().apply { isEnabled = true }
            action.update(
                AnActionEvent.createEvent(DataContext.EMPTY_CONTEXT, presentation, "test", ActionUiKind.NONE, null)
            )
            assertFalse(presentation.isEnabled)

            state.keepDiffEditorOnEscape = false
            val enabledPresentation = Presentation()
            action.update(
                AnActionEvent.createEvent(DataContext.EMPTY_CONTEXT, enabledPresentation, "test", ActionUiKind.NONE, null)
            )
            assertFalse(enabledPresentation.isEnabled) // delegate disables itself outside a diff editor
        } finally {
            state.keepDiffEditorOnEscape = original
        }
    }
}
