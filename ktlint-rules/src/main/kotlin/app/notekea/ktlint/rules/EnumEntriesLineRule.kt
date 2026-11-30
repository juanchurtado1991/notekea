package app.notekea.ktlint.rules

import app.notekea.ktlint.rules.NotekeaRuleSetProvider.Companion.RULE_SET_ID
import com.pinterest.ktlint.rule.engine.core.api.ElementType.CLASS_BODY
import com.pinterest.ktlint.rule.engine.core.api.ElementType.COMMA
import com.pinterest.ktlint.rule.engine.core.api.ElementType.ENUM_ENTRY
import com.pinterest.ktlint.rule.engine.core.api.ElementType.WHITE_SPACE
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.EditorConfig
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.MAX_LINE_LENGTH_PROPERTY
import com.pinterest.ktlint.rule.engine.core.api.ifAutocorrectAllowed
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.com.intellij.psi.impl.source.tree.LeafPsiElement

/**
 * The entries of an enum go on one line when they fit and each is only a name: `NOTE, DATE`. An entry with
 * arguments, a body, an annotation or a comment keeps the enum as it is.
 */
class EnumEntriesLineRule :
    NotekeaRule(
        id = RULE_ID,
        properties = setOf(MAX_LINE_LENGTH_PROPERTY)
    ) {
    private val gapTypes = setOf(
        COMMA,
        WHITE_SPACE
    )
    private var maxLineLength = Int.MAX_VALUE

    override fun beforeFirstNode(editorConfig: EditorConfig) {
        maxLineLength = editorConfig[MAX_LINE_LENGTH_PROPERTY]
    }

    override fun beforeVisitChildNodes(node: ASTNode, emit: Emit) {
        val entries = node.takeIf { it.elementType == CLASS_BODY }
            ?.getChildren(null)
            ?.filter { it.elementType == ENUM_ENTRY }
            .orEmpty()
        val isPlain = entries.size > 1 && entries.all { PLAIN.matches(input = it.text) }
        if (!isPlain) {
            return
        }
        val between = generateSequence(seed = entries.first().treeNext) { it.treeNext }
            .takeWhile { it != entries.last() }
            .filter { it.elementType != ENUM_ENTRY }
            .toList()
        val breaks = between.filter { it.isLineBreak() }
        val start = entries.first().startOffset
        val end = entries.last().startOffset + entries.last().textLength
        val joined = node.fileNode().text.substring(start, end).replace(regex = BREAKS, replacement = " ")
        val length = entries.first().lineIndent().length + joined.length
        val isOnlyGaps = between.all { it.elementType in gapTypes }
        if (!isOnlyGaps || breaks.isEmpty() || length > maxLineLength) {
            return
        }
        emit(start, ERROR_MESSAGE, true).ifAutocorrectAllowed {
            breaks.forEach { (it as LeafPsiElement).rawReplaceWithText(" ") }
        }
    }

    companion object {
        private val BREAKS = Regex(pattern = "\\s*\\n\\s*")
        private const val ERROR_MESSAGE = "The entries of an enum go on one line when they fit"
        private val PLAIN = Regex(pattern = "[A-Za-z_][A-Za-z0-9_]*\\s*[,;]?")
        private const val RULE_ID = "$RULE_SET_ID:enum-entries-line"
    }
}
