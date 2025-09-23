package com.example.ninja

import com.intellij.ide.actions.CreateFileAction
import com.intellij.ide.actions.CreateFileFromTemplateAction
import com.intellij.ide.actions.CreateFileFromTemplateDialog
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.InputValidatorEx
import com.intellij.psi.PsiDirectory
import com.intellij.psi.PsiFile
import org.jetbrains.kotlin.idea.KotlinFileType
import org.jetbrains.kotlin.idea.KotlinIcons
import org.jetbrains.kotlin.idea.base.resources.KotlinBundle
import org.jetbrains.kotlin.idea.core.ShortenReferences
import org.jetbrains.kotlin.idea.core.getFqNameWithImplicitPrefixOrRoot
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtFunction
import org.jetbrains.kotlin.psi.KtPsiFactory
import javax.swing.Icon

class CreateComposableFunAction : CreateFileFromTemplateAction(
    "New Composable Function",
    "Create a new Composable function",
    KotlinFileType.INSTANCE.icon
), DumbAware {

    override fun getActionName(directory: PsiDirectory?, newName: String, templateName: String?): String {
        return "New Composable Function"
    }

    override fun buildDialog(project: Project, directory: PsiDirectory, builder: CreateFileFromTemplateDialog.Builder) {
        builder.setTitle("New Composable Function")

        builder.addKind(
            "Composable Component",
            KotlinIcons.FUNCTION,
            "ComposableComponent"
        )

        builder.setValidator(LocalNameValidator())
    }

    override fun createFile(name: String?, templateName: String?, dir: PsiDirectory?): PsiFile? {
        val project = dir?.project ?: return null
        name ?: return null
        templateName ?: return null

        return when (templateName) {
            "ComposableComponent" -> createComposableFun(name, dir)
            else -> null
        }
    }

    private fun createComposableFun(name: String, dir: PsiDirectory): KtFile? {
        val (funName, directory) = run {
            val mkDirs = CreateFileAction.MkDirs(
                name.replace('.', '/'),
                dir
            )
            Pair(mkDirs.newName, mkDirs.directory)
        }
        val project = directory.project
        val packageName = directory.getFqNameWithImplicitPrefixOrRoot()
        val psiFactory = KtPsiFactory(project)

        val newKotlinSource = """
            package ${packageName.asString()}

            import androidx.compose.foundation.layout.Column
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.tooling.preview.Preview

            @Composable
            fun $funName(modifier: Modifier = Modifier) = Column(
                modifier = modifier,
            ) {
                // TODO: Implement your composable here
            }

            @Preview
            @Composable
            private fun ${funName}Preview() {
                $funName()
            }
        """.trimIndent()

        val newPsiFile = psiFactory.createFile(
            fileName = "${funName}.kt",
            text = newKotlinSource
        ).let { directory.add(it) as KtFile }

        newPsiFile.declarations.asSequence().filterIsInstance<KtFunction>().forEach {
            ShortenReferences.DEFAULT.process(it)
        }

        newPsiFile.declarations.asSequence()
            .filterIsInstance<KtFunction>()
            .firstOrNull()
            ?.navigate(true)

        return newPsiFile
    }

    private class LocalNameValidator : InputValidatorEx {
        override fun getErrorText(inputString: String): String? {
            return if (inputString.trim().isEmpty()) {
                KotlinBundle.message("action.new.file.error.empty.name")
            } else null
        }

        override fun checkInput(inputString: String): Boolean = true

        override fun canClose(inputString: String): Boolean = getErrorText(inputString) == null
    }
}