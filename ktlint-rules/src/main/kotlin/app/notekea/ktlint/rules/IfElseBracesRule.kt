package app.notekea.ktlint.rules

import app.notekea.ktlint.rules.NotekeaRuleSetProvider.Companion.RULE_SET_ID
import com.pinterest.ktlint.rule.engine.core.api.ElementType.BLOCK
import com.pinterest.ktlint.rule.engine.core.api.ElementType.ELSE
import com.pinterest.ktlint.rule.engine.core.api.ElementType.ELSE_KEYWORD
import com.pinterest.ktlint.rule.engine.core.api.ElementType.IF
import com.pinterest.ktlint.rule.engine.core.api.ElementType.THEN
import com.pinterest.ktlint.rule.engine.core.api.ElementType.VALUE_ARGUMENT
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.EditorConfig
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.MAX_LINE_LENGTH_PROPERTY
import com.pinterest.ktlint.rule.engine.core.api.ifAutocorrectAllowed
import org.jetbrains.kotlin.com.intellij.lang.ASTNode

/**
 * An `if … else` that does not fit on one line puts both branches in braces instead of breaking the line:
 * `val label = if (isShown) {` then `hideLabel` then `} else {` then `showLabel` then `}`. One that fits stays.
 */
class IfElseBracesRule :
    NotekeaRule(
        id = RULE_ID,
        properties = setOf(MAX_LINE_LENGTH_PROPERTY)
    ) {
    private var maxLineLength = Int.MAX_VALUE

    override fun beforeFirstNode(editorConfig: EditorConfig) {
        maxLineLength = editorConfig[MAX_LINE_LENGTH_PROPERTY]
    }

    override fun beforeVisitChildNodes(node: ASTNode, emit: Emit) {
        val then = node.takeIf { it.elementType == IF }?.findChildByType(THEN)?.firstChildNode
        val otherwise = node.findChildByType(ELSE)?.firstChildNode
        val isBare = then != null && otherwise != null &&
            then.elementType != BLOCK && otherwise.elementType != BLOCK && otherwise.elementType != IF
        // An `if` passed as an argument is named instead (`notekea:name-compound-expression`).
        val isArgument = node.treeParent?.elementType == VALUE_ARGUMENT
        if (!isBare || isArgument || node.isInsideString() || node.isInCondition()) {
            return
        }
        val joined = node.text.replace(regex = BREAKS, replacement = " ")
        val fits = node.lineLengthBefore() + joined.length + node.restOfLine().trimEnd().length <= maxLineLength
        if (fits && !node.text.contains(other = LINE_BREAK)) {
            return
        }
        val fitsBraced = listOf(then, otherwise).all { fitsInBraces(expression = it, maxLineLength = maxLineLength) }
        if (!fitsBraced) {
            return
        }
        emit(node.startOffset, ERROR_MESSAGE, true).ifAutocorrectAllowed {
            then.setWhiteSpaceBefore(text = " ")
            wrapInBraces(expression = then)
            node.findChildByType(ELSE_KEYWORD)?.setWhiteSpaceBefore(text = " ")
            otherwise.setWhiteSpaceBefore(text = " ")
            wrapInBraces(expression = otherwise)
        }
    }

    companion object {
        private val BREAKS = Regex(pattern = "\\s*\\n\\s*")
        private const val ERROR_MESSAGE = "An if-else that does not fit on one line puts its branches in braces"
        private const val RULE_ID = "$RULE_SET_ID:if-else-braces"
    }
}
