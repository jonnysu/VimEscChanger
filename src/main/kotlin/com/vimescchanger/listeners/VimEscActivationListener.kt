package com.vimescchanger.listeners

import com.intellij.openapi.application.ApplicationActivationListener
import com.intellij.openapi.wm.IdeFrame
import com.vimescchanger.core.VimEscCoordinator

/** Restores the previous input method when the IDE loses focus and reapplies on return. */
class VimEscActivationListener : ApplicationActivationListener {
    override fun applicationActivated(ideFrame: IdeFrame) {
        VimEscCoordinator.onApplicationActivated()
    }

    override fun applicationDeactivated(ideFrame: IdeFrame) {
        VimEscCoordinator.onApplicationDeactivated()
    }
}
