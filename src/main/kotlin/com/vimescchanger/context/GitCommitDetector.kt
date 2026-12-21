package com.vimescchanger.context

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindowManager

/**
 * Best-effort detection of a Git commit message editor.
 *
 * There is no single reliable platform API for the commit field; we combine
 * the raw COMMIT_EDITMSG file name with the active tool window id.
 */
class GitCommitDetector {
    fun isCommitMessage(project: Project, editor: Editor): Boolean {
        if (editor.virtualFile?.name?.contains("COMMIT_EDITMSG", ignoreCase = true) == true) {
            return true
        }
        val activeId = ToolWindowManager.getInstance(project).activeToolWindowId ?: return false
        return activeId.contains("commit", ignoreCase = true)
    }
}
