package app.notekea.ktlint.rules

import app.notekea.ktlint.rules.NotekeaRuleSetProvider.Companion.RULE_SET_ID
import com.pinterest.ktlint.rule.engine.core.api.ElementType.BLOCK
import com.pinterest.ktlint.rule.engine.core.api.ElementType.LBRACE
import com.pinterest.ktlint.rule.engine.core.api.ElementType.RBRACE
import com.pinterest.ktlint.rule.engine.core.api.ElementType.WHITE_SPACE
import com.pinterest.ktlint.rule.engine.core.api.ifAutocorrectAllowed
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.com.intellij.psi.impl.source.tree.LeafPsiElement

/**
 * A blank line separates a statement that spans several lines from its neighbours. A block of statements of one
 * line each has no blank lines: `logger.e(…)` then `reduce { … }`.
 */
class StatementSpacingRule : NotekeaRule(id = RULE_ID) {
    private val braces = setOf(
        LBRACE,
        RBRACE
    )

    override fun beforeVisitChildNodes(
        node: ASTNode,
        emit: Emit
    ) {
        if (node.elementType != BLOCK) {
            return
        }
        val statements = node.codeChildren().filterNot { it.elementType in braces }
        val isCompact = statements.none { it.text.contains(other = LINE_BREAK) }
        statements.zipWithNext().forEach { (previous, next) ->
            if (isCompact) {
                closeUp(statement = next, previous = previous, emit = emit)
                return@forEach
            }
            val needsBlankLine = previous.text.contains(other = LINE_BREAK) ||
                next.text.contains(other = LINE_BREAK)
            val gap = gapBefore(statement = next, previous = previous)
            val hasBlankLine = gap == null || gap.text.count { it == LINE_BREAK_CHAR } >= BLANK_LINE_BREAKS
            if (needsBlankLine && !hasBlankLine) {
                emit(next.startOffset, ERROR_MESSAGE, true).ifAutocorrectAllowed {
                    (gap as LeafPsiElement).rawReplaceWithText(LINE_BREAK + gap.text)
                }
            }
        }
    }

    /** Takes out the blank lines between two statements of one line, when no comment stands between them. */
    private fun closeUp(statement: ASTNode, previous: ASTNode, emit: Emit) {
        val between = generateSequence(seed = previous.treeNext) { it.treeNext }.takeWhile {
            it != statement
        }.toList()
        val gap = between.singleOrNull()?.takeIf { it.elementType == WHITE_SPACE } ?: return
        val breaks = gap.text.count { it == LINE_BREAK_CHAR }
        if (breaks < BLANK_LINE_BREAKS) {
            return
        }
        emit(statement.startOffset, COMPACT_MESSAGE, true).ifAutocorrectAllowed {
            val indent = gap.text.substringAfterLast(delimiter = LINE_BREAK)
            (gap as LeafPsiElement).rawReplaceWithText(LINE_BREAK + indent)
        }
    }

    /**
     * The line break that separates [statement], with the comments written above it, from [previous]; null when
     * a blank line already stands somewhere between them or they share a line.
     */
    private fun gapBefore(statement: ASTNode, previous: ASTNode): ASTNode? {
        val between = generateSequence(seed = previous.treeNext) { it.treeNext }.takeWhile {
            it != statement
        }.toList()
        val breaks = between.filter { it.elementType == WHITE_SPACE && it.isLineBreak() }
        val hasBlankLine = breaks.any { gap ->
            gap.text.count { it == LINE_BREAK_CHAR } >= BLANK_LINE_BREAKS
        }
        return breaks.firstOrNull().takeIf { !hasBlankLine }
    }

    companion object {
        private const val BLANK_LINE_BREAKS = 2
        private const val COMPACT_MESSAGE = "A block of statements of one line has no blank lines"
        private const val ERROR_MESSAGE = "A blank line goes around a statement of several lines"
        private const val LINE_BREAK_CHAR = '\n'
        private const val RULE_ID = "$RULE_SET_ID:statement-spacing"
    }
}
