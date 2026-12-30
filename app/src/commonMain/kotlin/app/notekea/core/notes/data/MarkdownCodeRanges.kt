package app.notekea.core.notes.data

import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.CancellationToken
import org.intellij.markdown.parser.MarkdownParser

class MarkdownCodeRanges {
    private val parser = MarkdownParser(
        GFMFlavourDescriptor(),
        false,
        CancellationToken.NonCancellable
    )

    fun of(markdown: String): List<IntRange> = codeRanges(parser.buildMarkdownTreeFromString(markdown as CharSequence))

    private fun codeRanges(node: ASTNode): List<IntRange> = if (node.type in CODE_TYPES) {
        listOf(node.startOffset until node.endOffset)
    } else {
        node.children.flatMap { codeRanges(it) }
    }

    private companion object {
        val CODE_TYPES = setOf(
            MarkdownElementTypes.CODE_FENCE,
            MarkdownElementTypes.CODE_BLOCK,
            MarkdownElementTypes.CODE_SPAN
        )
    }
}
