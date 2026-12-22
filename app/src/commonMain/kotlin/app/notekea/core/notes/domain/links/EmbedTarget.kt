package app.notekea.core.notes.domain.links

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath

/**
 * What a link or embed names when the vault cannot tell: a target that resolves to a file or a note is that one, and
 * only one that resolves to nothing, or a text read without its vault, is told by its name.
 */
object EmbedTarget {
    // With a letter in it, as every file's extension has: "Release 1.2" is a note.
    private val EXTENSION = Regex("\\.(?=\\d*[A-Za-z])[A-Za-z0-9]{1,8}$")

    /** Whether [target] is named as a file: its name before any `|` and `#` has an extension other than `.md`. */
    fun isFile(target: String): Boolean {
        val name = nameOf(target)

        return EXTENSION.containsMatchIn(name) &&
            !name.endsWith(RelativePath.MARKDOWN_EXTENSION, true)
    }

    /** Without its folders, label, width or heading. */
    fun nameOf(target: String): String = target
        .substringBefore(delimiter = MarkdownSyntax.LINK_LABEL_SEPARATOR_CHAR)
        .let { MarkdownPatterns.withoutTableEscape(it) }
        .substringBefore(delimiter = MarkdownSyntax.HEADING_ANCHOR_CHAR)
        .substringAfterLast(RelativePath.SEPARATOR)
        .trim()
}
