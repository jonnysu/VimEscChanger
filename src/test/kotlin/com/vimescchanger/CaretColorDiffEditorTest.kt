package com.vimescchanger

import com.intellij.openapi.editor.EditorFactory
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.vimescchanger.indicators.IndicatorUpdater
import com.vimescchanger.model.ImState
import com.vimescchanger.settings.VimEscSettings
import java.awt.Color

class CaretColorDiffEditorTest : BasePlatformTestCase() {

    fun testEmbeddedViewerCaretIsTinted() {
        val factory = EditorFactory.getInstance()
        val editor = factory.createViewer(factory.createDocument("diff"), project)
        try {
            IndicatorUpdater.update(project, ImState.ENGLISH)
            assertEquals(Color(0x4C, 0xAF, 0x50), editor.caretModel.allCarets.first().visualAttributes.color)

            IndicatorUpdater.update(project, ImState.CHINESE)
            assertEquals(Color(0xE5, 0x39, 0x35), editor.caretModel.allCarets.first().visualAttributes.color)
        } finally {
            factory.releaseEditor(editor)
            VimEscSettings.getInstance().state.showCaretColor = true
        }
    }
}
