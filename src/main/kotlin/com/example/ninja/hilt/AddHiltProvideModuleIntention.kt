package com.example.ninja.hilt

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.util.findParentOfType
import com.intellij.psi.util.parentOfType
import com.example.ninja.findKotlinType
import org.jetbrains.kotlin.idea.core.ShortenReferences
import org.jetbrains.kotlin.idea.core.getFqNameWithImplicitPrefixOrRoot
import org.jetbrains.kotlin.idea.refactoring.fqName.fqName
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtPsiFactory
import org.jetbrains.kotlin.psi.KtSuperTypeEntry
import org.jetbrains.kotlin.psi.KtTypeReference
import org.jetbrains.kotlin.psi.namedFunctionRecursiveVisitor

class AddHiltProvideModuleIntention : PsiElementBaseIntentionAction(), IntentionAction {
    override fun startInWriteAction(): Boolean = true

    override fun getText(): String {
        return "Hilt用の `@Provides` が含まれるモジュールを作る"
    }

    override fun getFamilyName(): String {
        return "Ninja"
    }

    override fun checkFile(file: PsiFile?): Boolean {
        return file is KtFile
    }

    override fun isAvailable(project: Project, editor: Editor?, element: PsiElement): Boolean {
        return element.parentOfType<KtTypeReference>()?.parent is KtSuperTypeEntry
    }

    override fun invoke(project: Project, editor: Editor?, element: PsiElement) {
        val psiFactory = KtPsiFactory(project)

        val ktTypeReference = element.findParentOfType<KtTypeReference>()
            ?.takeIf { it.parent is KtSuperTypeEntry }
            ?: return

        val interfaceElement = ktTypeReference.findKotlinType() ?: return
        val ktClass = element.findParentOfType<KtClass>() ?: return
        val directory = element.containingFile?.containingDirectory ?: return
        val packageName = directory.getFqNameWithImplicitPrefixOrRoot()

        val interfaceShortName = interfaceElement.fqName?.shortNameOrSpecial() ?: run {
            thisLogger().warn("interfaceShortName is null : ${interfaceElement.fqName}")
            return
        }
        if (interfaceShortName.isSpecial) {
            thisLogger().info("interfaceElement is unexpected type : ${interfaceElement.fqName}")
            return
        }

        val className = ktClass.name ?: run {
            thisLogger().warn("ktClass.name is null")
            return
        }

        val moduleName = "${className.replace("Impl$".toRegex(), "")}Module"

        val ktFile = psiFactory.createFile(
            fileName = "$moduleName.kt",
            text = buildString {
                appendLine("package $packageName")
                appendLine()
                appendLine("@dagger.Module")
                appendLine("@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)")
                appendLine("internal object $moduleName {")
                appendLine("    @dagger.Provides")
                appendLine("    fun provide${interfaceShortName.asString()}(): ${interfaceShortName.asString()} {")
                appendLine("        return ${className}()")
                appendLine("    }")
                appendLine("}")
            },
        ).let {
            directory.add(it) as KtFile
        }.let {
            ShortenReferences.DEFAULT.process(it)
        }

        var namedFun: KtNamedFunction? = null
        ktFile.accept(namedFunctionRecursiveVisitor { namedFun = it })
        namedFun?.navigate(true)
    }
}
