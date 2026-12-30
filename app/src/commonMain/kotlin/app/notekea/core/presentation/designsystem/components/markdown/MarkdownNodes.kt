package app.notekea.core.presentation.designsystem.components.markdown

import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.LineMarks
import org.intellij.markdown.IElementType
import org.intellij.markdown.ast.ASTNode

internal fun nodesOf(node: ASTNode, types: Set<IElementType>): List<ASTNode> {
    val root = generateSequence(node) { it.parent }.last()
    val found = mutableListOf<ASTNode>()
    val pending = ArrayDeque(listOf(root))

    while (pending.isNotEmpty()) {
        val next = pending.removeFirst()
        if (next.type in types) found += next
        pending.addAll(0, next.children)
    }

    return found
}

internal fun blankLinesBefore(node: ASTNode, content: String): Int {
    val lines = content
        .substring(startIndex = 0, endIndex = node.startOffset)
        .split(NEW_LINE_CHAR)

    val gap = lines.asReversed().takeWhile(::isEmptyQuoted)
    val breaks = if (gap.size == lines.size) gap.size - 1 else gap.size

    return (breaks - 1).coerceAtLeast(0)
}

private fun isEmptyQuoted(line: String): Boolean = LineMarks.of(line = line).run {
    text.isBlank() &&
        !isHeading &&
        !isListItem &&
        !isTableRow &&
        !isCallout
}
