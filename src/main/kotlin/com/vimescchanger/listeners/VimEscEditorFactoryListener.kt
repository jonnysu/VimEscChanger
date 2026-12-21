package com.vimescchanger.listeners

import com.intellij.openapi.editor.event.EditorFactoryEvent
import com.intellij.openapi.editor.event.EditorFactoryListener

/** Attaches our caret listener to every newly created editor. */
class VimEscEditorFactoryListener : EditorFactoryListener {
    override fun editorCreated(event: EditorFactoryEvent) {
        EditorAttachments.attach(event.editor)
    }
}
