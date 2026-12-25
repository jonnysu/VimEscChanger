package com.vimescchanger.listeners

import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.StartupActivity

/**
 * Forces the application-level ESC listener to instantiate at startup.
 * Automatic context-based caret/focus switching was intentionally removed;
 * the only behavior is ESC -> ensure English (see [EscapeImeListener]).
 */
class VimEscStartupActivity : StartupActivity {
    override fun runActivity(project: Project) {
        // Touching the services instantiates them and registers their AWT dispatchers.
        EscapeImeListener.getInstance()
        PopupVimNavigationListener.getInstance()
        CaretColorPollingService.getInstance()
        KeepDiffEditorOnEscapeAction.install()
    }
}
