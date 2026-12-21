package com.vimescchanger.context

import com.vimescchanger.model.ContextKind
import com.vimescchanger.model.ImTarget
import com.vimescchanger.model.RuleInput
import com.vimescchanger.settings.SettingsState

/** Pure target-selection logic: defaults, then scenario override, then custom rules. */
class RuleEngine(private val settings: SettingsState) {
    fun pick(input: RuleInput): ImTarget {
        var target = settings.scenarioTargets[input.kind.name]
            ?.let { runCatching { ImTarget.valueOf(it) }.getOrNull() }
            ?: defaultFor(input.kind)

        for (rule in settings.customRules) {
            if (!rule.enabled || rule.pattern.isBlank()) continue
            val haystack = if (rule.scope == "FILE") input.fileName else input.lineText
            if (haystack.isEmpty()) continue
            val matched = try {
                Regex(rule.pattern).find(haystack) != null
            } catch (t: Throwable) {
                false
            }
            if (matched) {
                target = runCatching { ImTarget.valueOf(rule.target) }.getOrDefault(target)
                break
            }
        }
        return target
    }

    private fun defaultFor(kind: ContextKind): ImTarget = when (kind) {
        ContextKind.CODE, ContextKind.TOOL_WINDOW, ContextKind.UNKNOWN -> ImTarget.ENGLISH
        ContextKind.COMMENT, ContextKind.STRING, ContextKind.GIT_COMMIT -> ImTarget.CHINESE
    }
}
