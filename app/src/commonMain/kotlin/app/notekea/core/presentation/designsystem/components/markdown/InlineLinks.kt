package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.AnnotatedString
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.findChildOfType
import org.intellij.markdown.ast.getTextInNode

/** A link to `inline:<id>` stands for inline content drawn by the caller; its text is what a copy keeps. */
object InlineLinks {
    const val PREFIX = "inline:"

    fun of(id: String, text: String): String = "[$text]($PREFIX$id)"

    fun annotate(builder: AnnotatedString.Builder, content: String, child: ASTNode): Boolean {
        if (child.type != MarkdownElementTypes.INLINE_LINK) return false

        val destination = child
            .findChildOfType(MarkdownElementTypes.LINK_DESTINATION)
            ?.getTextInNode(allFileText = content)
            ?.toString()
            .orEmpty()

        if (!destination.startsWith(PREFIX)) return false

        val text = child
            .findChildOfType(type = MarkdownElementTypes.LINK_TEXT)
            ?.getTextInNode(allFileText = content)
            ?.toString()
            .orEmpty()
            .removeSurrounding(prefix = "[", suffix = "]")
            .replace("\\", "")

        builder.appendInlineContent(destination.removePrefix(PREFIX), text.ifEmpty { " " })

        return true
    }
}
