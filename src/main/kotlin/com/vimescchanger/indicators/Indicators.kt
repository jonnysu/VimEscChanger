package com.vimescchanger.indicators

import com.intellij.openapi.util.Disposer
import com.intellij.openapi.editor.CaretVisualAttributes
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory
import com.intellij.openapi.wm.WindowManager
import com.vimescchanger.model.ImState
import com.vimescchanger.settings.VimEscSettings
import java.awt.Color
/** Tints the caret in a single editor according to the current input method. */
object CaretIndicator {
    private val ENGLISH_COLOR = Color(0x4C, 0xAF, 0x50)
    private val CHINESE_COLOR = Color(0xE5, 0x39, 0x35)
    private val OFF_COLOR = Color(0x9E, 0x9E, 0x9E)

    fun apply(editor: Editor, state: ImState) {
        if (!VimEscSettings.getInstance().state.showCaretColor) return
        if (editor.isDisposed) return
        val color = when (state) {
            ImState.ENGLISH -> ENGLISH_COLOR
            ImState.CHINESE -> CHINESE_COLOR
            ImState.OFF -> OFF_COLOR
            ImState.UNKNOWN -> null
        } ?: return
        editor.caretModel.allCarets.forEach { caret ->
            // Preserve the existing shape/weight/thickness (IdeaVim sets a BLOCK
            // caret in normal mode) and change only the color. Overwriting with
            // Weight.NORMAL here turns the block caret into a bar, looking like
            // insert mode just moved the caret.
            val current = caret.visualAttributes
            caret.setVisualAttributes(
                CaretVisualAttributes(color, current.weight, current.shape, current.thickness)
            )
        }
    }

    fun clear(editor: Editor) {
        if (editor.isDisposed) return
        editor.caretModel.allCarets.forEach {
            it.setVisualAttributes(CaretVisualAttributes.DEFAULT)
        }
    }
}

/** Status bar widget showing 中 / EN / OFF / ?. */
class VimEscStatusBarWidgetFactory : StatusBarWidgetFactory {
    override fun getId(): String = "vimescchanger.Status"
    override fun getDisplayName(): String = "vimEscChanger"
    override fun isAvailable(project: Project): Boolean =
        VimEscSettings.getInstance().state.showStatusBarWidget

    override fun createWidget(project: Project): StatusBarWidget = VimEscStatusBarWidget()
    override fun disposeWidget(widget: StatusBarWidget) = Disposer.dispose(widget)
    override fun canBeEnabledOn(statusBar: StatusBar): Boolean = true
}

class VimEscStatusBarWidget : StatusBarWidget, StatusBarWidget.TextPresentation {
    @Volatile
    var state: ImState = ImState.UNKNOWN

    override fun ID(): String = "vimescchanger.Status"
    override fun getPresentation(): StatusBarWidget.WidgetPresentation = this
    override fun install(statusBar: StatusBar) = Unit
    override fun dispose() = Unit

    override fun getText(): String = when (state) {
        ImState.ENGLISH -> "EN"
        ImState.CHINESE -> "中"
        ImState.OFF -> "OFF"
        ImState.UNKNOWN -> "?"
    }

    override fun getTooltipText(): String = "vimEscChanger: ${state.name}"
    override fun getAlignment(): Float = 0.5f
}

/** Pushes the observed state to the widget and all editors of a project. */
object IndicatorUpdater {
    fun update(project: Project, state: ImState) {
        val statusBar = WindowManager.getInstance().getStatusBar(project)
        if (statusBar != null) {
            val widget = statusBar.getWidget("vimescchanger.Status") as? VimEscStatusBarWidget
            if (widget != null) {
                widget.state = state
                statusBar.updateWidget("vimescchanger.Status")
            }
        }
        if (VimEscSettings.getInstance().state.showCaretColor) {
            // EditorFactory covers embedded editors too (Git diff / Compare views),
            // which are not exposed as TextEditor in FileEditorManager.allEditors.
            EditorFactory.getInstance().allEditors
                .filter { !it.isDisposed && it.project == project }
                .forEach { CaretIndicator.apply(it, state) }
        }
    }
}
