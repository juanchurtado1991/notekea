package app.notekea.ktlint.rules

import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.com.intellij.psi.impl.source.tree.LeafPsiElement
import org.jetbrains.kotlin.psi.KtPsiFactory

/** Puts [expression] inside braces of its own, on lines of its own: `-> foo()` becomes `-> {\n    foo()\n}`. */
internal fun wrapInBraces(expression: ASTNode) {
    val factory = KtPsiFactory(expression.psi.project, false)
    // `Unit` alone in braces is an unused expression: a branch that does nothing is `{}`.
    if (expression.text == UNIT) {
        expression.treeParent.replaceChild(expression, factory.createEmptyBody().node)
        return
    }
    val indent = expression.lineIndent()
    val inner = expression.text.replace(LINE_BREAK, LINE_BREAK + INDENT)
    val block = factory.createBlock(inner).node
    val gaps = block.getChildren(null).filter { it.isLineBreak() }
    (gaps.first() as LeafPsiElement).rawReplaceWithText(LINE_BREAK + indent + INDENT)
    (gaps.last() as LeafPsiElement).rawReplaceWithText(LINE_BREAK + indent)
    expression.treeParent.replaceChild(expression, block)
}

private const val UNIT = "Unit"

/** Whether every line of [expression] still fits within [maxLineLength] once it moves one level in, in braces. */
internal fun fitsInBraces(expression: ASTNode, maxLineLength: Int): Boolean {
    val lines = expression.text.split(LINE_BREAK)
    val first = expression.lineIndent().length + INDENT.length + lines.first().length
    val others = lines.drop(n = 1).map { it.length + INDENT.length }

    return (listOf(first) + others).all { it <= maxLineLength }
}
