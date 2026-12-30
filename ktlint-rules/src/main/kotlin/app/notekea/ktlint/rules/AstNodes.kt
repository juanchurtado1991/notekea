package app.notekea.ktlint.rules

import com.pinterest.ktlint.rule.engine.core.api.ElementType.ANDAND
import com.pinterest.ktlint.rule.engine.core.api.ElementType.BINARY_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.BLOCK_COMMENT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.EOL_COMMENT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.KDOC
import com.pinterest.ktlint.rule.engine.core.api.ElementType.OPERATION_REFERENCE
import com.pinterest.ktlint.rule.engine.core.api.ElementType.OROR
import com.pinterest.ktlint.rule.engine.core.api.ElementType.WHITE_SPACE
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.com.intellij.psi.impl.source.tree.LeafPsiElement
import org.jetbrains.kotlin.com.intellij.psi.impl.source.tree.PsiWhiteSpaceImpl

internal const val INDENT = "    "
internal const val LINE_BREAK = "\n"
internal const val MIN_LOGICAL_OPERANDS = 3

internal val commentTypes = setOf(
    BLOCK_COMMENT,
    EOL_COMMENT,
    KDOC
)
private val logicalOperators = setOf(
    ANDAND,
    OROR
)

internal fun ASTNode.firstLeaf(): ASTNode = generateSequence(this) {
    it.firstChildNode
}.last()

internal fun ASTNode.lastLeaf(): ASTNode = generateSequence(this) { it.lastChildNode }.last()

internal fun ASTNode.previousLeaf(): ASTNode? {
    val withPrevious = generateSequence(seed = this) { it.treeParent }.firstOrNull {
        it.treePrev != null
    }
    return withPrevious?.treePrev?.lastLeaf()
}

internal fun ASTNode.isLineBreak(): Boolean =
    elementType == WHITE_SPACE && text.contains(LINE_BREAK)

internal fun ASTNode.startsLine(): Boolean = firstLeaf().previousLeaf()?.isLineBreak() ?: true

internal fun ASTNode.lineIndent(): String {
    val lineBreak = generateSequence(seed = firstLeaf().previousLeaf()) { it.previousLeaf() }
        .firstOrNull { it.isLineBreak() }
    return lineBreak?.text?.substringAfterLast(LINE_BREAK).orEmpty()
}

internal fun ASTNode.isLogicalExpression(): Boolean = elementType == BINARY_EXPRESSION &&
    findChildByType(OPERATION_REFERENCE)?.firstChildNode?.elementType in logicalOperators

internal fun ASTNode.logicalOperators(): List<ASTNode> = getChildren(null).flatMap { child ->
    when {
        child.elementType == OPERATION_REFERENCE -> listOf(child)
        child.isLogicalExpression() -> child.logicalOperators()
        else -> emptyList()
    }
}

internal fun ASTNode.fileNode(): ASTNode = generateSequence(this) { it.treeParent }.last()

internal fun ASTNode.lineLengthUpToEnd(): Int {
    val end = startOffset + textLength
    val text = fileNode().text
    return end -
        (
            text.lastIndexOf(
                string = LINE_BREAK,
                startIndex = (end - 1).coerceAtLeast(0)
            ) +
                1
        )
}

internal fun ASTNode.restOfLine(): String {
    val end = startOffset + textLength
    return fileNode().text.substring(startIndex = end).substringBefore(LINE_BREAK)
}

internal fun ASTNode.moveToNewLine(indent: String) {
    setWhiteSpaceBefore(LINE_BREAK + indent)
}

/** [text] is never empty. */
internal fun ASTNode.setWhiteSpaceBefore(text: String) {
    val previous = firstLeaf().previousLeaf()
    if (previous?.elementType == WHITE_SPACE) {
        (previous as LeafPsiElement).rawReplaceWithText(text)
    } else {
        treeParent.addChild(PsiWhiteSpaceImpl(text), this)
    }
}
