package com.vimescchanger

import com.intellij.psi.PsiDocumentManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.vimescchanger.context.ContextAnalyzer
import com.vimescchanger.model.ContextKind

class ContextAnalyzerTest : BasePlatformTestCase() {
    private fun kindAtCaret(text: String): ContextKind {
        myFixture.configureByText("Foo.java", text)
        val editor = myFixture.editor
        PsiDocumentManager.getInstance(project).commitDocument(editor.document)
        return ContextAnalyzer().analyze(project, editor, editor.caretModel.offset).kind
    }

    fun testComment() {
        assertEquals(
            ContextKind.COMMENT,
            kindAtCaret("class Foo { // comm<caret>ent\n}")
        )
    }

    fun testStringLiteral() {
        assertEquals(
            ContextKind.STRING,
            kindAtCaret("class Foo { String s = \"str<caret>ing\";\n}")
        )
    }

    fun testCode() {
        assertEquals(
            ContextKind.CODE,
            kindAtCaret("class Fo<caret>o {}\n")
        )
    }
}
