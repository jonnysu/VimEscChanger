package com.vimescchanger.listeners

import com.intellij.openapi.editor.event.EditorFactoryEvent
import com.intellij.openapi.editor.event.EditorFactoryListener
import com.vimescchanger.indicators.CaretIndicator
import com.vimescchanger.model.ImState
import com.vimescchanger.settings.VimEscSettings

/** Attaches our caret listener and applies the current IME color to new editors. */
class VimEscEditorFactoryListener : EditorFactoryListener {
    override fun editorCreated(event: EditorFactoryEvent) {
        val editor = event.editor
        EditorAttachments.attach(editor)
        if (!VimEscSettings.getInstance().state.showCaretColor) return
        val state = CaretColorPollingService.getInstance().currentState()
        if (state != ImState.UNKNOWN) {
            CaretIndicator.apply(editor, state)
        }
    }
}
