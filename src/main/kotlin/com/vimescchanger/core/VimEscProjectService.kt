package com.vimescchanger.core

import com.intellij.openapi.Disposable
import com.intellij.openapi.project.Project
import com.vimescchanger.model.CaretSnapshot
import com.vimescchanger.settings.VimEscSettings

/** Per-project holder for the debouncer and the most recent caret snapshot. */
class VimEscProjectService : Disposable {
    val debouncer = Debouncer {
        VimEscSettings.getInstance().state.debounceMs.toLong()
    }

    @Volatile
    var lastSnapshot: CaretSnapshot? = null

    override fun dispose() {
        debouncer.dispose()
        lastSnapshot = null
    }

    companion object {
        @JvmStatic
        fun getInstance(project: Project): VimEscProjectService =
            project.getService(VimEscProjectService::class.java)
    }
}
