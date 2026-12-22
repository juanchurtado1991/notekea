package app.notekea.core.notes.domain.links

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath

/** Whether an embed names a file or a note, the one rule every view and finder uses. */
object EmbedTarget {
    private val EXTENSION = Regex("\\.[A-Za-z0-9]{1,8}$")

    /** Whether [target] names a file, not a note: its name before any `|` and `#` has an extension other than `.md`. */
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
