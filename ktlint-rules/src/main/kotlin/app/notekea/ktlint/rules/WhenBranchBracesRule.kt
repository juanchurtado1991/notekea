package app.notekea.ktlint.rules

import app.notekea.ktlint.rules.NotekeaRuleSetProvider.Companion.RULE_SET_ID
import com.pinterest.ktlint.rule.engine.core.api.ElementType.ARROW
import com.pinterest.ktlint.rule.engine.core.api.ElementType.BLOCK
import com.pinterest.ktlint.rule.engine.core.api.ElementType.WHEN
import com.pinterest.ktlint.rule.engine.core.api.ElementType.WHEN_ENTRY
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.EditorConfig
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.MAX_LINE_LENGTH_PROPERTY
import com.pinterest.ktlint.rule.engine.core.api.ifAutocorrectAllowed
import org.jetbrains.kotlin.com.intellij.lang.ASTNode

/**
 * A `when` with a branch of several lines puts every branch in braces, so they read alike. A `when` of branches of
 * one line each stays a table: `task.isDone -> TaskWhen.DONE`; so does one whose branch would not fit in braces.
 */
class WhenBranchBracesRule :
    NotekeaRule(
        id = RULE_ID,
        properties = setOf(MAX_LINE_LENGTH_PROPERTY)
    ) {
    private var maxLineLength = Int.MAX_VALUE

    override fun beforeFirstNode(editorConfig: EditorConfig) {
        maxLineLength = editorConfig[MAX_LINE_LENGTH_PROPERTY]
    }

    override fun beforeVisitChildNodes(node: ASTNode, emit: Emit) {
        if (node.elementType != WHEN || node.isInsideString()) {
            return
        }
        val bodies = node.getChildren(null)
            .filter { it.elementType == WHEN_ENTRY }
            .mapNotNull { bodyOf(entry = it) }
        val isSpanning = bodies.any { it.text.contains(other = LINE_BREAK) }
        if (!isSpanning) {
            return
        }
        val bare = bodies.filter { it.elementType != BLOCK }
        if (bare.any { !fitsInBraces(expression = it, maxLineLength = maxLineLength) }) {
            return
        }
        bare.forEach { body ->
            emit(body.startOffset, ERROR_MESSAGE, true).ifAutocorrectAllowed {
                wrapInBraces(expression = body)
            }
        }
    }

    /** What the branch does: the expression after its `->`. */
    private fun bodyOf(entry: ASTNode): ASTNode? {
        val arrow = entry.findChildByType(ARROW) ?: return null
        return generateSequence(seed = arrow.treeNext) { it.treeNext }.firstOrNull { it in entry.codeChildren() }
    }

    companion object {
        private const val ERROR_MESSAGE = "Every branch of a when with a branch of several lines goes in braces"
        private const val RULE_ID = "$RULE_SET_ID:when-branch-braces"
    }
}
