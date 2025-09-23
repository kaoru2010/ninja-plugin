package com.example.ninja

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtPsiFactory
import org.jetbrains.kotlin.psi.KtValueArgumentList
import org.jetbrains.kotlin.psi.psiUtil.parents

class AddMappingParameterListIntention : PsiElementBaseIntentionAction(), IntentionAction {
    override fun startInWriteAction(): Boolean = true

    override fun getText(): String {
        return "Model to model mapping モデルからモデルへのマッピング"
    }

    override fun getFamilyName(): String {
        return "Ninja Plugin"
    }

    override fun isAvailable(project: Project, editor: Editor?, element: PsiElement): Boolean {
        val ktValueArgumentList = element.parents.filterIsInstance<KtValueArgumentList>().firstOrNull()
        return ktValueArgumentList != null && ktValueArgumentList.parent is KtCallExpression
    }

    override fun invoke(project: Project, editor: Editor?, element: PsiElement) {
        val psiFactory = KtPsiFactory(project)
        val ktValueArgumentList = element.parents.filterIsInstance<KtValueArgumentList>().firstOrNull() ?: return
        val descriptor = ktValueArgumentList.descriptor() ?: return
        val parameters = ktValueArgumentList.arguments
        val enclosedFun = element.parents.filterIsInstance<KtNamedFunction>().firstOrNull() ?: return
        val sourceObjectName = when {
            enclosedFun.receiverTypeReference != null -> "this"
            else -> enclosedFun.valueParameters.firstOrNull()?.name
        } ?: return

        for (parameterDescriptor in descriptor.valueParameters) {
            val name = parameterDescriptor.name.identifier
            ktValueArgumentList.addArgument(psiFactory.createArgument("$name = ${sourceObjectName}.${name}"))
        }
    }
}