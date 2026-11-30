package app.notekea.ktlint.rules

import app.notekea.ktlint.rules.NotekeaRuleSetProvider.Companion.RULE_SET_ID
import com.pinterest.ktlint.rule.engine.core.api.ElementType.ANNOTATION_ENTRY
import com.pinterest.ktlint.rule.engine.core.api.ElementType.LPAR
import com.pinterest.ktlint.rule.engine.core.api.ElementType.RPAR
import com.pinterest.ktlint.rule.engine.core.api.ElementType.VALUE_ARGUMENT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.VALUE_ARGUMENT_LIST
import com.pinterest.ktlint.rule.engine.core.api.ElementType.VALUE_ARGUMENT_NAME
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.EditorConfig
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.MAX_LINE_LENGTH_PROPERTY
import com.pinterest.ktlint.rule.engine.core.api.ifAutocorrectAllowed
import org.jetbrains.kotlin.com.intellij.lang.ASTNode

/**
 * A call with two or more named arguments puts them on its line when they fit and each is simple (see
 * [isSimpleArgument]): `isInView(note = it, view = view)`; else one per line. A call inside a condition, a string
 * or an annotation stays as it is.
 */
class NamedArgumentsPerLineRule :
    NotekeaRule(
        id = RULE_ID,
        properties = setOf(MAX_LINE_LENGTH_PROPERTY)
    ) {
    private var maxLineLength = Int.MAX_VALUE

    override fun beforeFirstNode(editorConfig: EditorConfig) {
        maxLineLength = editorConfig[MAX_LINE_LENGTH_PROPERTY]
    }

    override fun beforeVisitChildNodes(node: ASTNode, emit: Emit) {
        val isChecked = node.elementType == VALUE_ARGUMENT_LIST &&
            node.treeParent?.elementType != ANNOTATION_ENTRY
        if (!isChecked) {
            return
        }
        val arguments = node.getChildren(null).filter { it.elementType == VALUE_ARGUMENT }
        val namedCount = arguments.count { it.findChildByType(VALUE_ARGUMENT_NAME) != null }
        val hasComment = node.getChildren(null).any { it.elementType in commentTypes }
        val isSkipped = hasComment || node.isInsideString() || node.isInCondition()
        if (namedCount < MIN_NAMED_ARGUMENTS || isSkipped) {
            return
        }
        val isOnOneLine = node.getChildren(null).none { it.isLineBreak() }
        val isSimple = arguments.all { it.isSimpleArgument() }
        val goesOnOneLine = isSimple && fitsOnOneLine(list = node, arguments = arguments)
        when {
            goesOnOneLine && !isOnOneLine -> {
                emit(node.startOffset, JOIN_MESSAGE, true).ifAutocorrectAllowed {
                    arguments.first().setWhiteSpaceBefore()
                    arguments.drop(n = 1).forEach { it.setWhiteSpaceBefore(text = " ") }
                    node.findChildByType(RPAR)?.setWhiteSpaceBefore()
                }
            }

            !goesOnOneLine -> {
                spread(list = node, arguments = arguments, emit = emit)
            }
        }
    }

    private fun spread(list: ASTNode, arguments: List<ASTNode>, emit: Emit) {
        val indent = list.lineIndent()
        arguments.filterNot { it.startsLine() }.forEach { argument ->
            emit(argument.startOffset, SPREAD_MESSAGE, true).ifAutocorrectAllowed {
                argument.moveToNewLine(indent = indent + INDENT)
            }
        }
        val closing = list.findChildByType(RPAR)?.takeIf { !it.startsLine() } ?: return
        emit(closing.startOffset, CLOSING_MESSAGE, true).ifAutocorrectAllowed {
            closing.moveToNewLine(indent = indent)
        }
    }

    /** Whether the call, its arguments joined, fits on the line it opens on, with what follows its `)`. */
    private fun fitsOnOneLine(list: ASTNode, arguments: List<ASTNode>): Boolean {
        val opening = list.findChildByType(LPAR) ?: return false
        val closing = list.findChildByType(RPAR) ?: return false
        val inside = arguments.joinToString(separator = SEPARATOR) { it.text }
        val after = closing.restOfLine().trimEnd().length
        val length = opening.lineLengthUpToEnd() + inside.length + closing.textLength + after
        return !inside.contains(other = LINE_BREAK) && length <= maxLineLength
    }

    companion object {
        private const val CLOSING_MESSAGE = "The closing parenthesis goes on its own line"
        private const val JOIN_MESSAGE = "Simple named arguments that fit go on the call's line"
        private const val MIN_NAMED_ARGUMENTS = 2
        private const val RULE_ID = "$RULE_SET_ID:named-arguments-per-line"
        private const val SEPARATOR = ", "
        private const val SPREAD_MESSAGE = "Each argument of this call goes on its own line"
    }
}
