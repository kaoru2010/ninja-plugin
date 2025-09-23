package com.example.ninja

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiModifier
import com.intellij.psi.PsiWhiteSpace
import org.jetbrains.kotlin.idea.base.psi.replaced
import org.jetbrains.kotlin.idea.core.setVisibility
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtPsiFactory
import org.jetbrains.kotlin.psi.psiUtil.visibilityModifier

class ExtractFunctionToSeparateFileIntention: PsiElementBaseIntentionAction(), IntentionAction {
    override fun startInWriteAction(): Boolean = true

    override fun getText(): String {
        return "Composable 関数を独立したファイルに移動する"
    }

    override fun getFamilyName(): String {
        return "Ninja Plugin"
    }

    override fun checkFile(file: PsiFile?): Boolean = file is KtFile

    override fun isAvailable(project: Project, editor: Editor?, element: PsiElement): Boolean {
        val ktNamedFunction = element.parent as? KtNamedFunction ?: return false
        return ktNamedFunction.isTopLevel
    }

    override fun invoke(project: Project, editor: Editor?, element: PsiElement) {
        val psiFactory = KtPsiFactory(project)

        val ktNamedFunction = element.parent as? KtNamedFunction ?: return
        val funName = ktNamedFunction.name ?: return

        ktNamedFunction.visibilityModifier()?.changePrivateToInternal(psiFactory)

        val newKtFile = psiFactory.createFile(
            fileName = "${funName}.kt",
            text = makeInitialFileBodyString(ktNamedFunction.containingKtFile)
        ).let {
            ktNamedFunction.containingFile.containingDirectory.add(it) as KtFile
        }

        newKtFile.addAfter(psiFactory.createDeclaration(ktNamedFunction.text), newKtFile.lastChild)

        val ktNamedFunctionsToBeDeleted = mutableListOf(ktNamedFunction)

        ktNamedFunction.containingKtFile.declarations.asSequence()
            .filterIsInstance<KtNamedFunction>()
            .filter { it.name?.startsWith(funName) == true && it.name?.contains("Preview") == true }
            .forEach { previewFun ->
                previewFun.setVisibility(KtTokens.PRIVATE_KEYWORD)
                newKtFile.addAfter(psiFactory.createDeclaration(previewFun.text), newKtFile.lastChild)
                ktNamedFunctionsToBeDeleted += previewFun
            }

        ktNamedFunctionsToBeDeleted.forEach {
            val prevWhiteSpace = it.prevSibling as? PsiWhiteSpace
            it.delete()
            prevWhiteSpace?.delete()
        }
    }

    private fun PsiElement.changePrivateToInternal(psiFactory: KtPsiFactory): PsiElement {
        return if (text == PsiModifier.PRIVATE) {
            replaced(psiFactory.createModifier(KtTokens.INTERNAL_KEYWORD))
        } else this
    }

    private fun makeInitialFileBodyString(sourceKtFile: KtFile): String {
        return buildString {
            sourceKtFile.packageDirective?.text?.let {
                appendLine(it)
                appendLine()
            }

            for (importDirective in sourceKtFile.importDirectives) {
                appendLine(importDirective.text)
            }
        }
    }
}