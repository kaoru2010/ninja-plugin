package com.example.ninja

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.util.findParentOfType
import org.jetbrains.kotlin.builtins.isFunctionOrSuspendFunctionType
import org.jetbrains.kotlin.builtins.isSuspendFunctionType
import org.jetbrains.kotlin.idea.core.getOrCreateValueParameterList
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtPsiFactory
import org.jetbrains.kotlin.psi.KtValueArgumentList

class AddMissingArgumentsIntention : PsiElementBaseIntentionAction(), IntentionAction {

    override fun startInWriteAction(): Boolean = true

    override fun getText(): String {
        return "Component の不足しているコールバック引数を hoisting する"
    }

    override fun getFamilyName(): String {
        return "Ninja Plugin"
    }

    override fun checkFile(file: PsiFile?): Boolean {
        return file is KtFile
    }

    override fun isAvailable(project: Project, editor: Editor?, element: PsiElement): Boolean {
        if (!element.isInsideComposableFun()) return false

        return element.findParentOfType<KtValueArgumentList>() != null
    }

    override fun invoke(project: Project, editor: Editor?, element: PsiElement) {
        val psiFactory = KtPsiFactory(project)

        val containingFun = element.findParentOfType<KtNamedFunction>() ?: return
        val ktFile = element.containingFile as? KtFile ?: return
        val parameterList = containingFun.getOrCreateValueParameterList()
        val parameterNames = parameterList.parameters.mapNotNull { it.name }.toSet()

        val ktValueArgumentList = element.findParentOfType<KtValueArgumentList>() ?: return
        val existingArgumentNames = ktValueArgumentList.arguments
            .mapNotNull { it.getArgumentName()?.asName?.asString() }
            .toSet()
        ktValueArgumentList.descriptor()?.valueParameters?.asSequence()
            ?.filterNot { it.name.asString() in existingArgumentNames }
            ?.filter { it.type.isFunctionOrSuspendFunctionType }
            ?.filterNot { it.type.hasComposableAnnotation() }
            ?.forEach { funTypeDescriptor ->
                val name = funTypeDescriptor.name.asString()
                val kotlinType = funTypeDescriptor.type
                val lambdaTypeString = buildString {
                    if (kotlinType.isSuspendFunctionType) {
                        append("suspend ")
                    }
                    append("(")
                    append(kotlinType.arguments.dropLast(1).joinToString(", "))
                    append(") -> ")
                    append(kotlinType.arguments.lastOrNull() ?: "Unit")
                }
                val typeString = if (kotlinType.isMarkedNullable) "(${lambdaTypeString})?" else lambdaTypeString

                if (name !in parameterNames) {
                    parameterList.addParameterBefore(
                        psiFactory.createParameter("$name: $typeString"),
                        parameterList.parameters.firstOrNull { it.name == "modifier" },
                    )
                }

                ktValueArgumentList.addArgument(psiFactory.createArgument("$name = $name"))
            }
    }
}