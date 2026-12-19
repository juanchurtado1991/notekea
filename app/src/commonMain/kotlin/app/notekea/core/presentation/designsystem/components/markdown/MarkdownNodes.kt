package app.notekea.core.presentation.designsystem.components.markdown

import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import org.intellij.markdown.IElementType
import org.intellij.markdown.ast.ASTNode

private const val QUOTE_MARK = '>'

/** Every node of [types] in the document [node] is in, in the text's order. */
internal fun nodesOf(node: ASTNode, types: Set<IElementType>): List<ASTNode> {
    val root = generateSequence(seed = node) { it.parent }.last()
    val found = mutableListOf<ASTNode>()
    val pending = ArrayDeque(elements = listOf(root))

    while (pending.isNotEmpty()) {
        val next = pending.removeFirst()
        if (next.type in types) found += next
        pending.addAll(index = 0, elements = next.children)
    }

    return found
}

/** How many empty lines of [content], quoted ones too, are right before [node]. */
internal fun blankLinesBefore(node: ASTNode, content: String): Int {
    val gap = content
        .substring(startIndex = 0, endIndex = node.startOffset)
        .takeLastWhile {
            it.isWhitespace() || it == QUOTE_MARK
        }

    return (gap.count { it == NEW_LINE_CHAR } - 1).coerceAtLeast(minimumValue = 0)
}
