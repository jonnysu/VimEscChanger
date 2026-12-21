package com.vimescchanger.context

import com.intellij.openapi.application.runReadAction
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiLiteralValue
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.util.PsiTreeUtil
import com.vimescchanger.model.CaretContext
import com.vimescchanger.model.ContextKind

/** Determines whether the caret sits in code, a comment, or a string literal. */
class ContextAnalyzer {
    fun analyze(project: Project, editor: Editor, offset: Int): CaretContext {
        val document = editor.document
        val lineText = safeLineText(document, offset)
        val fileName = editor.virtualFile?.name ?: ""

        val kind = runReadAction {
            val psiFile = PsiDocumentManager.getInstance(project).getPsiFile(document)
                ?: return@runReadAction ContextKind.CODE

            var element: PsiElement? =
                psiFile.findElementAt(offset.coerceAtMost(document.textLength))
            if (element == null || element is PsiWhiteSpace) {
                element = psiFile.findElementAt((offset - 1).coerceAtLeast(0))
            }
            if (element == null) return@runReadAction ContextKind.CODE

            if (element is PsiComment ||
                PsiTreeUtil.getParentOfType(element, PsiComment::class.java) != null
            ) {
                return@runReadAction ContextKind.COMMENT
            }
            if (element is PsiLiteralValue ||
                PsiTreeUtil.getParentOfType(element, PsiLiteralValue::class.java) != null
            ) {
                return@runReadAction ContextKind.STRING
            }

            // Kotlin string templates do not implement PsiLiteralValue. Detect by
            // class name so we avoid a compile-time dependency on the Kotlin plugin.
            var current: PsiElement? = element
            while (current != null) {
                val name = current.javaClass.name
                if (name.contains("KtStringTemplateExpression") ||
                    name.contains("KtLiteralStringTemplateEntry")
                ) {
                    return@runReadAction ContextKind.STRING
                }
                current = current.parent
            }
            ContextKind.CODE
        }

        return CaretContext(kind, lineText, fileName, offset)
    }

    private fun safeLineText(document: Document, offset: Int): String = try {
        val safe = offset.coerceIn(0, document.textLength)
        val line = document.getLineNumber(safe)
        document.getText(
            TextRange.create(document.getLineStartOffset(line), document.getLineEndOffset(line))
        )
    } catch (t: Throwable) {
        ""
    }
}
