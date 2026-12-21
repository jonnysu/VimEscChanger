package com.vimescchanger.model

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project

/** The observed state of the operating system input method. */
enum class ImState {
    ENGLISH, CHINESE, OFF, UNKNOWN
}

/** What the plugin wants the input method to become. */
enum class ImTarget {
    ENGLISH, CHINESE, PREVIOUS
}

/** The semantic context of the caret. */
enum class ContextKind {
    CODE, COMMENT, STRING, GIT_COMMIT, TOOL_WINDOW, UNKNOWN
}

/** Result of an OS-level switch attempt. */
data class SwitchResult(
    val ok: Boolean,
    val observed: ImState,
    val detail: String = ""
)

/** Input to the pure target-selection logic. */
data class RuleInput(
    val kind: ContextKind,
    val lineText: String,
    val fileName: String
)

/** Result of context analysis. */
data class CaretContext(
    val kind: ContextKind,
    val lineText: String = "",
    val fileName: String = "",
    val offset: Int = 0
)

/**
 * Snapshot passed across the debounce boundary. Holds an [Editor] only for
 * the short debounce window; consumers must check [Editor.isDisposed] and
 * [Project.isDisposed] before use.
 */
data class CaretSnapshot(
    val project: Project,
    val editor: Editor,
    val offset: Int,
    val windowHandle: Long
) {
    val isValid: Boolean
        get() = !project.isDisposed && !editor.isDisposed
}
