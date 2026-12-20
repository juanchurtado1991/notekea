package app.notekea.core.notes.domain.links

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath

/** What an embed's target names: a file or a note, told the one way the editor's views and finders all read it. */
object EmbedTarget {
    private val EXTENSION = Regex(pattern = "\\.[A-Za-z0-9]{1,8}$")

    /**
     * Whether [target], written as an embed's (`photo.png`, `Folder/report.pdf|300`, `Note#Heading`), names a file
     * and not a note: its name, before any `|` (escaped in a table) and `#`, has an extension other than `.md`.
     */
    fun isFile(target: String): Boolean {
        val name = nameOf(target = target)

        return EXTENSION.containsMatchIn(input = name) &&
            !name.endsWith(suffix = RelativePath.MARKDOWN_EXTENSION, ignoreCase = true)
    }

    /** The file or note name [target] leads to, without its folders, label, width or heading. */
    fun nameOf(target: String): String = target
        .substringBefore(delimiter = MarkdownSyntax.LINK_LABEL_SEPARATOR_CHAR)
        .let { MarkdownPatterns.withoutTableEscape(target = it) }
        .substringBefore(delimiter = MarkdownSyntax.HEADING_ANCHOR_CHAR)
        .substringAfterLast(delimiter = RelativePath.SEPARATOR)
        .trim()
}
