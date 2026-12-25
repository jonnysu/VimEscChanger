package com.vimescchanger.settings

import com.vimescchanger.model.ContextKind

/** One user-defined regex rule: when [pattern] matches, switch to [target]. */
data class CustomRule(
    var pattern: String = "",
    var target: String = "ENGLISH",
    var scope: String = "LINE",
    var enabled: Boolean = true
) {
    override fun toString(): String = "$pattern -> $target ($scope)"
}

/** Serializable, mutable settings model. */
data class SettingsState(
    var enabled: Boolean = true,
    var scenarioTargets: MutableMap<String, String> = defaultScenarioTargets(),
    var customRules: MutableList<CustomRule> = mutableListOf(),
    var showCaretColor: Boolean = true,
    var showStatusBarWidget: Boolean = true,
    var popupVimNavigation: Boolean = true,
    var keepDiffEditorOnEscape: Boolean = true,
    var debugLogging: Boolean = false,
    var debounceMs: Int = 150,
    var suppressionMs: Int = 400,
    var readBackTimeoutMs: Int = 600
) {
    /** Deep copy so the Configurable can edit without mutating live state. */
    fun copyState(): SettingsState = copy(
        scenarioTargets = scenarioTargets.toMutableMap(),
        customRules = customRules.map { it.copy() }.toMutableList()
    )

    companion object {
        fun defaultScenarioTargets(): MutableMap<String, String> = mutableMapOf(
            ContextKind.CODE.name to "ENGLISH",
            ContextKind.COMMENT.name to "CHINESE",
            ContextKind.STRING.name to "CHINESE",
            ContextKind.GIT_COMMIT.name to "CHINESE",
            ContextKind.TOOL_WINDOW.name to "ENGLISH",
            ContextKind.UNKNOWN.name to "ENGLISH"
        )
    }
}
