package com.example.ninja

import com.intellij.psi.PsiElement
import com.intellij.psi.util.findParentOfType
import org.jetbrains.kotlin.idea.caches.resolve.analyze
import org.jetbrains.kotlin.idea.core.resolveType
import org.jetbrains.kotlin.idea.refactoring.fqName.fqName
import org.jetbrains.kotlin.psi.KtAnnotated
import org.jetbrains.kotlin.psi.KtAnnotationEntry
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtTypeReference
import org.jetbrains.kotlin.resolve.BindingContext
import org.jetbrains.kotlin.types.KotlinType

fun KtTypeReference.findKotlinType() = this.analyze().get(BindingContext.TYPE, this)

fun PsiElement.isInsideComposableFun(): Boolean {
    val containingFunction = findParentOfType<KtNamedFunction>()
    return containingFunction?.hasAnnotationWithShortNameSafe("Composable") == true
}

/**
 * IntelliJ Plug-in SDK 側の hasAnnotationWithShortName 関数を誤って呼び出すと NoSuchMethodError が発生するので避ける
 */
fun KtAnnotated.hasAnnotationWithShortNameSafe(name: String): Boolean {
    return annotationEntries.mapNotNull { it?.shortName?.asString() }.contains(name)
}

/**
 * IntelliJ Plug-in SDK 側の findAnnotationWithShortName 関数を誤って呼び出すと NoSuchMethodError が発生するので避ける
 */
fun KtAnnotated.findAnnotationWithShortNameSafe(name: String): KtAnnotationEntry? {
    return annotationEntries.firstOrNull { it?.shortName?.asString() == name }
}