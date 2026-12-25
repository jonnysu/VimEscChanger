package com.vimescchanger.settings

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.dsl.builder.panel
import com.vimescchanger.core.VimEscCoordinator
import com.vimescchanger.model.ContextKind
import javax.swing.table.DefaultTableModel
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JTable
import javax.swing.JTextField

private val TARGETS = arrayOf("ENGLISH", "CHINESE", "OFF")

private val ContextKind.displayName: String
    get() = when (this) {
        ContextKind.CODE -> "Code (default)"
        ContextKind.COMMENT -> "Comment"
        ContextKind.STRING -> "String literal"
        ContextKind.GIT_COMMIT -> "Git commit message"
        ContextKind.TOOL_WINDOW -> "Tool window (Project / Terminal)"
        ContextKind.UNKNOWN -> "Unknown"
    }

/** Settings UI under Settings > Tools > vimEscChanger. */
class VimEscConfigurable : Configurable {
    private val settings get() = VimEscSettings.getInstance()

    private lateinit var enabledCb: JCheckBox
    private lateinit var caretCb: JCheckBox
    private lateinit var statusCb: JCheckBox
    private lateinit var popupVimCb: JCheckBox
    private lateinit var keepDiffCb: JCheckBox
    private lateinit var debugCb: JCheckBox
    private lateinit var debounceTf: JTextField
    private lateinit var suppressionTf: JTextField
    private lateinit var timeoutTf: JTextField
    private val scenarioCombos = mutableMapOf<ContextKind, JComboBox<String>>()
    private val rulesModel = DefaultTableModel(arrayOf("Pattern", "Target", "Scope", "Enabled"), 0)
    private lateinit var rulesTable: JTable

    override fun getDisplayName(): String = "vimEscChanger"

    override fun createComponent(): JComponent = panel {
        group("General") {
            row {
                checkBox("Enable automatic input-method switching").apply { enabledCb = component }
            }
            row {
                checkBox("Tint caret by current input method").apply { caretCb = component }
            }
            row {
                checkBox("Show input method in status bar").apply { statusCb = component }
            }
            row {
                checkBox("Use j/k to navigate popups (instead of search)")
                    .apply { popupVimCb = component }
                    .comment("In File Structure (Ctrl+F12) and other popups, j/k move down/up.")
            }
            row {
                checkBox("Keep diff/compare editor open on ESC")
                    .apply { keepDiffCb = component }
                    .comment("ESC will not close Git diff / Compare tabs.")
            }
            row {
                checkBox("Enable debug logging (idea.log)").apply { debugCb = component }
            }
        }
        group("Scenario targets") {
            for (kind in ContextKind.entries) {
                row(kind.displayName) {
                    comboBox(TARGETS.toList()).apply { scenarioCombos[kind] = component }
                }
            }
        }
        group("Timing (ms)") {
            row("Debounce:") { textField().apply { debounceTf = component } }
            row("Suppression:") { textField().apply { suppressionTf = component } }
            row("Read-back timeout:") { textField().apply { timeoutTf = component } }
        }
        group("Custom rules (regex)") {
            row {
                cell(JBScrollPane(JTable(rulesModel).also { rulesTable = it }))
            }
            row {
                button("Add rule") { addRule() }
                button("Remove rule") { removeRule() }
            }
            row {
                label("Scope LINE matches the current line; FILE matches the file name. First matching rule wins.")
            }
        }
    }

    override fun isModified(): Boolean = collectFromUi() != settings.state

    override fun apply() {
        settings.replaceState(collectFromUi())
        VimEscCoordinator.onSettingsChanged()
    }

    override fun reset() {
        val s = settings.state.copyState()
        enabledCb.isSelected = s.enabled
        caretCb.isSelected = s.showCaretColor
        statusCb.isSelected = s.showStatusBarWidget
        popupVimCb.isSelected = s.popupVimNavigation
        keepDiffCb.isSelected = s.keepDiffEditorOnEscape
        debugCb.isSelected = s.debugLogging
        debounceTf.text = s.debounceMs.toString()
        suppressionTf.text = s.suppressionMs.toString()
        timeoutTf.text = s.readBackTimeoutMs.toString()
        for (kind in ContextKind.entries) {
            scenarioCombos[kind]?.selectedItem = s.scenarioTargets[kind.name] ?: "ENGLISH"
        }
        rulesModel.setRowCount(0)
        for (rule in s.customRules) {
            rulesModel.addRow(arrayOf(rule.pattern, rule.target, rule.scope, rule.enabled))
        }
    }

    private fun collectFromUi(): SettingsState {
        val s = SettingsState(
            enabled = enabledCb.isSelected,
            showCaretColor = caretCb.isSelected,
            showStatusBarWidget = statusCb.isSelected,
            popupVimNavigation = popupVimCb.isSelected,
            keepDiffEditorOnEscape = keepDiffCb.isSelected,
            debugLogging = debugCb.isSelected,
            debounceMs = debounceTf.text.toIntOrNull() ?: 150,
            suppressionMs = suppressionTf.text.toIntOrNull() ?: 400,
            readBackTimeoutMs = timeoutTf.text.toIntOrNull() ?: 600
        )
        for (kind in ContextKind.entries) {
            s.scenarioTargets[kind.name] = scenarioCombos[kind]?.selectedItem as? String ?: "ENGLISH"
        }
        for (i in 0 until rulesModel.rowCount) {
            s.customRules.add(
                CustomRule(
                    pattern = rulesModel.getValueAt(i, 0) as? String ?: "",
                    target = rulesModel.getValueAt(i, 1) as? String ?: "ENGLISH",
                    scope = rulesModel.getValueAt(i, 2) as? String ?: "LINE",
                    enabled = rulesModel.getValueAt(i, 3) as? Boolean ?: true
                )
            )
        }
        return s
    }

    private fun addRule() {
        val pattern = Messages.showInputDialog("Regex pattern:", "Add Rule", null) ?: return
        if (pattern.isBlank()) return
        rulesModel.addRow(arrayOf(pattern, "ENGLISH", "LINE", true))
    }

    private fun removeRule() {
        val row = rulesTable.selectedRow
        if (row >= 0) rulesModel.removeRow(row)
    }
}
