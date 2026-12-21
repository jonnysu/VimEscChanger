package com.vimescchanger.listeners

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.event.CaretEvent
import com.intellij.openapi.editor.event.CaretListener
import com.intellij.openapi.util.Key
import com.vimescchanger.core.VimEscCoordinator

/** Idempotently attaches a caret listener to an editor. */
object EditorAttachments {
    private val ATTACHED_KEY = Key.create<Boolean>("VimEscChanger.CaretListenerAttached")

    fun attach(editor: Editor) {
        if (editor.project == null || editor.isDisposed) return
        if (editor.getUserData(ATTACHED_KEY) == true) return
        editor.putUserData(ATTACHED_KEY, true)

        editor.caretModel.addCaretListener(object : CaretListener {
            override fun caretPositionChanged(event: CaretEvent) {
                VimEscCoordinator.onCaretMoved(event.editor)
            }
        })
    }
}
