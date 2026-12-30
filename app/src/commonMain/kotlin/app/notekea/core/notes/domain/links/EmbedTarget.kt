package app.notekea.core.notes.domain.links

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath

object EmbedTarget {
    // Extensions need a letter, so "Release 1.2" is a note.
    private val EXTENSION = Regex("\\.(?=\\d*[A-Za-z])[A-Za-z0-9]{1,8}$")

    fun isFile(target: String): Boolean {
        val name = nameOf(target)

        return EXTENSION.containsMatchIn(name) &&
            !name.endsWith(RelativePath.MARKDOWN_EXTENSION, true)
    }

    fun nameOf(target: String): String = target
        .substringBefore(delimiter = MarkdownSyntax.LINK_LABEL_SEPARATOR_CHAR)
        .let { MarkdownPatterns.withoutTableEscape(it) }
        .substringBefore(delimiter = MarkdownSyntax.HEADING_ANCHOR_CHAR)
        .substringAfterLast(RelativePath.SEPARATOR)
        .trim()
}
