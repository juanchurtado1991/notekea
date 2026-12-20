package app.notekea.core.presentation.designsystem.components.markdown

import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.LineMarks
import org.intellij.markdown.IElementType
import org.intellij.markdown.ast.ASTNode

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
    val lines = content
        .substring(startIndex = 0, endIndex = node.startOffset)
        .split(NEW_LINE_CHAR)

    // The node's own line up to it, and the lines above it with nothing but quote marks, as one gap.
    val gap = lines.asReversed().takeWhile(::isEmptyQuoted)
    val breaks = if (gap.size == lines.size) gap.size - 1 else gap.size

    return (breaks - 1).coerceAtLeast(minimumValue = 0)
}

// A line with no words: blank, or quote marks alone (">", "> >").
private fun isEmptyQuoted(line: String): Boolean = LineMarks.of(line = line).run {
    text.isBlank() &&
        !isHeading &&
        !isListItem &&
        !isTableRow &&
        !isCallout
}
