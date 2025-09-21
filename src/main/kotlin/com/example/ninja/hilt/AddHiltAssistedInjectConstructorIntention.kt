package com.example.ninja.hilt

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.example.ninja.findAnnotationWithShortNameSafe
import org.jetbrains.kotlin.idea.core.setVisibility
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtPsiFactory
import org.jetbrains.kotlin.psi.createPrimaryConstructorIfAbsent
import org.jetbrains.kotlin.psi.psiUtil.visibilityModifierType

class AddHiltAssistedInjectConstructorIntention : PsiElementBaseIntentionAction(), IntentionAction {

    override fun startInWriteAction(): Boolean = true

    override fun getText(): String {
        return "Hilt用の `@AssistedInject` がついているコンストラクタを作る"
    }

    override fun getFamilyName(): String {
        return "Ninja"
    }

    override fun checkFile(file: PsiFile?): Boolean {
        return file is KtFile
    }

    override fun isAvailable(project: Project, editor: Editor?, element: PsiElement): Boolean {
        return element.parent is KtClass
    }

    override fun invoke(project: Project, editor: Editor?, element: PsiElement) {
        val psiFactory = KtPsiFactory(project)

        val ktClass = element.parent as? KtClass ?: return
        val ktPrimaryConstructor = ktClass.createPrimaryConstructorIfAbsent()
            .also {
                if (!it.hasConstructorKeyword()) {
                    // TODO it.addConstructorKeyword()
                }
            }

        if (ktPrimaryConstructor.findAnnotationWithShortNameSafe("AssistedInject") == null) {
            ktPrimaryConstructor.addAnnotationEntry(psiFactory.createAnnotationEntry("@AssistedInject"))
        }

        if (ktClass.visibilityModifierType() == KtTokens.PRIVATE_KEYWORD) {
            ktClass.setVisibility(KtTokens.INTERNAL_KEYWORD)
        }

        // TODO: AssistedFactory実装は未完了
        // val factoryClassString = """
        // @AssistedFactory
        // interface ${ktClass.name}Factory {
        //     fun create(): ${ktClass.name}
        // }
        // """.trimIndent()
    }
}
