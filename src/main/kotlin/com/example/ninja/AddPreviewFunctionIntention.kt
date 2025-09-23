package com.example.ninja

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.impl.source.tree.LeafPsiElement
import com.intellij.psi.search.PsiShortNamesCache
import org.jetbrains.kotlin.idea.core.ShortenReferences
import org.jetbrains.kotlin.idea.refactoring.fqName.getKotlinFqName
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtFunction
import org.jetbrains.kotlin.psi.KtPsiFactory

class AddPreviewFunctionIntention : PsiElementBaseIntentionAction(), IntentionAction {
    override fun startInWriteAction(): Boolean = true

    override fun getText(): String {
        return "Preview 関数を生成する"
    }

    override fun getFamilyName(): String {
        return "Ninja Plugin"
    }

    override fun checkFile(file: PsiFile?): Boolean {
        return file is KtFile
    }

    override fun isAvailable(project: Project, editor: Editor?, element: PsiElement): Boolean {
        val isIdentifier = element is LeafPsiElement
        val isComposableFun = (element.parent as? KtFunction)?.hasAnnotationWithShortNameSafe("Composable") == true
        return isIdentifier && isComposableFun
    }

    override fun invoke(project: Project, editor: Editor?, element: PsiElement) {
        val psiFactory = KtPsiFactory(project)
        val previewFunName = "${element.text}Preview"
        val themeFunFqName = PsiShortNamesCache.getInstance(project)
            .getMethodsByName("ExtendedTheme", element.resolveScope)
            .firstOrNull()
        val previewFunBody = if (themeFunFqName != null) {
            """
                ${themeFunFqName.getKotlinFqName()} {
                    ${element.text}()
                }
            """.trimIndent()
        } else {
            "${element.text}()"
        }
        val previewFunString = """
            @androidx.compose.ui.tooling.preview.Preview
            @androidx.compose.runtime.Composable
            private fun $previewFunName() {
                $previewFunBody
            }
        """.trimIndent()
        val previewFun = psiFactory.createFunction(previewFunString)
        val added = (element.containingFile as? KtFile)?.add(previewFun)?.let {
            ShortenReferences.DEFAULT.process(it as KtElement)
        }

        added?.navigate(true)
    }
}