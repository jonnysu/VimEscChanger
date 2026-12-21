package com.vimescchanger.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

/** Application-level persisted settings, registered via plugin.xml. */
@State(name = "vimescchanger", storages = [Storage("vimescchanger.xml")])
class VimEscSettings : PersistentStateComponent<SettingsState> {
    private var myState: SettingsState = SettingsState()

    override fun getState(): SettingsState = myState

    override fun loadState(state: SettingsState) {
        myState = state
        applyDebugFlag()
    }

    /** Replace the live state (called by Configurable.apply). */
    fun replaceState(state: SettingsState) {
        myState = state
        applyDebugFlag()
    }

    private fun applyDebugFlag() {
        com.vimescchanger.util.VimEscLogger.debugEnabled = myState.debugLogging
    }

    companion object {
        @JvmStatic
        fun getInstance(): VimEscSettings =
            ApplicationManager.getApplication().getService(VimEscSettings::class.java)
    }
}
