package com.vimescchanger

import com.vimescchanger.context.RuleEngine
import com.vimescchanger.model.ContextKind
import com.vimescchanger.model.ImTarget
import com.vimescchanger.model.RuleInput
import com.vimescchanger.settings.CustomRule
import com.vimescchanger.settings.SettingsState
import org.junit.Assert.assertEquals
import org.junit.Test

class RuleEngineTest {
    private fun input(kind: ContextKind, line: String = "x", file: String = "A.java") =
        RuleInput(kind, line, file)

    @Test
    fun defaults() {
        val engine = RuleEngine(SettingsState())
        assertEquals(ImTarget.ENGLISH, engine.pick(input(ContextKind.CODE)))
        assertEquals(ImTarget.CHINESE, engine.pick(input(ContextKind.COMMENT)))
        assertEquals(ImTarget.CHINESE, engine.pick(input(ContextKind.STRING)))
        assertEquals(ImTarget.CHINESE, engine.pick(input(ContextKind.GIT_COMMIT)))
        assertEquals(ImTarget.ENGLISH, engine.pick(input(ContextKind.TOOL_WINDOW)))
        assertEquals(ImTarget.ENGLISH, engine.pick(input(ContextKind.UNKNOWN)))
    }

    @Test
    fun scenarioOverrideWins() {
        val state = SettingsState()
        state.scenarioTargets[ContextKind.COMMENT.name] = "ENGLISH"
        assertEquals(ImTarget.ENGLISH, RuleEngine(state).pick(input(ContextKind.COMMENT)))
    }

    @Test
    fun customRuleOverridesScenario() {
        val state = SettingsState()
        state.customRules.add(CustomRule("TODO", "ENGLISH", "LINE", true))
        assertEquals(
            ImTarget.ENGLISH,
            RuleEngine(state).pick(input(ContextKind.COMMENT, "// TODO fix"))
        )
    }

    @Test
    fun disabledRuleIsIgnored() {
        val state = SettingsState()
        state.customRules.add(CustomRule("TODO", "ENGLISH", "LINE", false))
        assertEquals(
            ImTarget.CHINESE,
            RuleEngine(state).pick(input(ContextKind.COMMENT, "// TODO fix"))
        )
    }

    @Test
    fun firstMatchingRuleWins() {
        val state = SettingsState()
        state.customRules.add(CustomRule("foo", "ENGLISH", "LINE", true))
        state.customRules.add(CustomRule("foo", "CHINESE", "LINE", true))
        assertEquals(ImTarget.ENGLISH, RuleEngine(state).pick(input(ContextKind.CODE, "foo")))
    }

    @Test
    fun fileScopeMatchesFileName() {
        val state = SettingsState()
        state.customRules.add(CustomRule("Test", "CHINESE", "FILE", true))
        assertEquals(
            ImTarget.CHINESE,
            RuleEngine(state).pick(input(ContextKind.CODE, "plain", "FooTest.java"))
        )
    }

    @Test
    fun invalidTargetFallsBackToExistingValue() {
        val state = SettingsState()
        state.customRules.add(CustomRule("foo", "NOPE", "LINE", true))
        assertEquals(ImTarget.ENGLISH, RuleEngine(state).pick(input(ContextKind.CODE, "foo")))
    }

    @Test
    fun invalidRegexIsIgnored() {
        val state = SettingsState()
        state.customRules.add(CustomRule("[", "CHINESE", "LINE", true))
        state.customRules.add(CustomRule("ok", "CHINESE", "LINE", true))
        assertEquals(ImTarget.CHINESE, RuleEngine(state).pick(input(ContextKind.CODE, "ok")))
    }
}
