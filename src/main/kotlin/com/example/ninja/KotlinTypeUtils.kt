package com.example.ninja

import com.intellij.psi.PsiElement
import com.intellij.psi.util.findParentOfType
import org.jetbrains.kotlin.descriptors.CallableDescriptor
import org.jetbrains.kotlin.descriptors.ClassConstructorDescriptor
import org.jetbrains.kotlin.descriptors.SimpleFunctionDescriptor
import org.jetbrains.kotlin.idea.caches.resolve.analyze
import org.jetbrains.kotlin.idea.caches.resolve.resolveToCall
import org.jetbrains.kotlin.idea.refactoring.fqName.fqName
import org.jetbrains.kotlin.load.java.descriptors.JavaCallableMemberDescriptor
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.psi.KtAnnotated
import org.jetbrains.kotlin.psi.KtAnnotationEntry
import org.jetbrains.kotlin.psi.KtCallElement
import org.jetbrains.kotlin.psi.KtClassLiteralExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtTypeReference
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.KtValueArgumentList
import org.jetbrains.kotlin.psi.psiUtil.getStrictParentOfType
import org.jetbrains.kotlin.resolve.BindingContext
import org.jetbrains.kotlin.resolve.lazy.BodyResolveMode
import org.jetbrains.kotlin.types.KotlinType
import org.jetbrains.kotlin.types.typeUtil.supertypes
import org.jetbrains.kotlin.idea.util.IdeDescriptorRenderers

private val KnownJavaTypeToKotlinType = mapOf(
    "java.util.List" to "List",
    "java.lang.String" to "String",
    "java.lang.Long" to "Long",
    "java.lang.Integer" to "Int",
    "java.lang.Boolean" to "Boolean",
)

fun String.convertKnownJavaTypeToKotlinType(): String {
    var ret = this
    for ((javaType, kotlinType) in KnownJavaTypeToKotlinType) {
        ret = ret.replace(javaType, kotlinType)
    }

    return when {
        ret.startsWith("List<") -> ret
        else -> "${ret}?"
    }
}

fun KotlinType.getDisplayType(): String {
    return IdeDescriptorRenderers.SOURCE_CODE_SHORT_NAMES_NO_ANNOTATIONS.renderType(this)
}

fun KtClassLiteralExpression.getTargetClassFqName(): FqName? {
    return resolveTypeSafe()?.arguments?.firstOrNull()?.type?.fqName
}

fun KtTypeReference.findKotlinType() = this.analyze().get(BindingContext.TYPE, this)

fun PsiElement.isInsideComposableFun(): Boolean {
    val containingFunction = findParentOfType<KtNamedFunction>()
    return containingFunction?.hasAnnotationWithShortNameSafe("Composable") == true
}

fun KtValueArgument.isModifierArgument(): Boolean {
    return getArgumentName()?.asName?.asString() == "modifier"
}

fun KtValueArgument.isOnClickArgument(): Boolean {
    return getArgumentName()?.asName?.asString() == "onClick"
}

fun Sequence<PsiElement>.findModifierArgument(): KtValueArgument? {
    return filterIsInstance<KtValueArgument>()
        .firstOrNull { it.isModifierArgument() }
}

/**
 * 関数呼び出しの引数リスト(KtValueArgumentList)から、関数宣言のパラメーターリスト(CallableDescriptor)を調べる。
 */
fun KtValueArgumentList.descriptor(): CallableDescriptor? {
    val calleeExpression = getStrictParentOfType<KtCallElement>()?.calleeExpression ?: return null
    val descriptor = calleeExpression.resolveToCall()?.resultingDescriptor
    if (descriptor is JavaCallableMemberDescriptor) return null
    return descriptor.takeIf { it is ClassConstructorDescriptor || it is SimpleFunctionDescriptor }
}

fun KotlinType.hasComposableAnnotation(): Boolean {
    return annotations.any { it.fqName?.shortName()?.asString() == "Composable" }
}

fun KotlinType.isViewModelType(): Boolean {
    return supertypes().any {
        it.fqName?.shortName()?.asString() == "ViewModel"
    }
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

/**
 * IntelliJ Plug-in SDK 側の関数を誤って呼び出すと NoSuchMethodError が発生するので避ける
 * BindingContextを使ってタイプを解決する
 */
fun KtExpression.resolveTypeSafe(): KotlinType? {
    val bindingContext = this.analyze(BodyResolveMode.PARTIAL)
    return bindingContext.getType(this)
}

/**
 * Extension function to get the type of a KtParameter
 */
fun org.jetbrains.kotlin.psi.KtParameter.type(): KotlinType? {
    return typeReference?.findKotlinType()
}
