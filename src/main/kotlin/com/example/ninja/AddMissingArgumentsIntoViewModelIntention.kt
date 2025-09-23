package com.example.ninja

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.JavaPsiFacade
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.util.findParentOfType
import org.jetbrains.kotlin.asJava.classes.KtUltraLightClass
import org.jetbrains.kotlin.builtins.isFunctionOrSuspendFunctionType
import org.jetbrains.kotlin.builtins.isSuspendFunctionType
import org.jetbrains.kotlin.idea.core.CollectingNameValidator
import org.jetbrains.kotlin.idea.core.KotlinNameSuggester
import org.jetbrains.kotlin.idea.core.ShortenReferences
import org.jetbrains.kotlin.idea.refactoring.fqName.fqName
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtPsiFactory
import org.jetbrains.kotlin.psi.KtValueArgumentList

class AddMissingArgumentsIntoViewModelIntention : PsiElementBaseIntentionAction(), IntentionAction {

    override fun startInWriteAction(): Boolean = true

    override fun getText(): String {
        return "Component の不足しているコールバック引数をViewModelに実装する"
    }

    override fun getFamilyName(): String {
        return "Ninja Plugin"
    }

    override fun checkFile(file: PsiFile?): Boolean {
        return file is KtFile
    }

    override fun isAvailable(project: Project, editor: Editor?, element: PsiElement): Boolean {
        if (!element.isInsideComposableFun()) return false

        val valueParameters = element.findParentOfType<KtNamedFunction>()
            ?.valueParameters
            ?: return false

        if (valueParameters.none { it.type()?.isViewModelType() == true }) {
            return false
        }

        return element.findParentOfType<KtValueArgumentList>() != null
    }

    override fun invoke(project: Project, editor: Editor?, element: PsiElement) {
        val psiFactory = KtPsiFactory(project)

        val containingFun = element.findParentOfType<KtNamedFunction>() ?: return
        val ktFile = element.containingFile as? KtFile ?: return
        val parameterList = containingFun.valueParameters
        val parameterNames = parameterList.mapNotNull { it.name }.toSet()

        val viewModelParameter: KtParameter = parameterList
            .firstOrNull { it.type()?.isViewModelType() == true }
            ?: return

        val viewModelClassWrapper = viewModelParameter.type()?.fqName?.let {
            JavaPsiFacade.getInstance(project).findClass(it.asString(), element.resolveScope)
        } as? KtUltraLightClass ?: return

        val viewModelClass = viewModelClassWrapper.kotlinOrigin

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
                val validator = CollectingNameValidator()
                val lambdaTypeString = buildString {
                    val argsStr = kotlinType.arguments.dropLast(1).joinToString { typeProjection ->
                        val argName = KotlinNameSuggester.suggestNamesByType(typeProjection.type, validator, "param")[0]
                        validator.addName(argName)
                        "$argName: $typeProjection"
                    }

                    if (kotlinType.isSuspendFunctionType) {
                        append("suspend ")
                    }
                    append("fun $name(")
                    append(argsStr)
                    append(")")
                    kotlinType.arguments.lastOrNull()?.takeIf { it.toString() != "Unit" }?.let {
                        append(": $it")
                    }
                    appendLine()
                    appendLine("{")
                    appendLine()
                    appendLine("}")
                }

                if (name !in parameterNames) {
                    val ktNamedFunction = psiFactory.createFunction(lambdaTypeString)
                    viewModelClass?.addDeclaration(ktNamedFunction)?.let {
                        ShortenReferences.DEFAULT.process(it)
                    }
                }

                ktValueArgumentList.addArgument(psiFactory.createArgument("$name = ${viewModelParameter.name}::$name"))
            }
    }
}