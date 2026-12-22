package app.notekea.editor.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * What a formatting toolbar button asks for; each placeholder comes already translated, so [MarkdownFormatter] holds no
 * words.
 */
sealed interface FormatAction {
    /** Written on lines of its own. */
    sealed interface Block : FormatAction

    /** Written inside its line, in place of the selection. */
    sealed interface Inline : FormatAction

    /** A format written as the same [mark] on both sides (`**`, `*`, `~~`, `==`, `` ` ``). */
    data class Wrap(
        val mark: String,
        val placeholder: String
    ) : Inline

    /** A way to start the selected lines: a heading, a list or a quote. */
    data class Line(
        val style: LineStyle,
        val placeholder: String
    ) : FormatAction

    /** An Obsidian callout of [type] (as written after `[!`), closed when [isFolded]. */
    data class Callout(
        val type: String,
        val title: String,
        val placeholder: String,
        val isFolded: Boolean
    ) : Block

    /** A table with a header of [columnNames] and [rows] rows of [cellText], the first header selected to type over. */
    data class Table(
        val columnNames: List<String>,
        val rows: Int,
        val cellText: String
    ) : Block

    data object Divider : Block

    /** An embedded file, [markdown] written as is on a line of its own, in place of the selection. */
    data class Embed(val markdown: String) : Block

    /**
     * A link to the note at [path] from [source]: `[[target]]`, with [target] its name (or path when the name is not
     * unique), or a Markdown link when the name holds what ends a wiki link early (`C# notes`).
     */
    data class NoteLink(
        val target: String,
        val path: RelativePath,
        val source: RelativePath?
    ) : Inline

    /** A web link, [markdown] as its dialog wrote it, in place of the selection. */
    data class WebLink(val markdown: String) : Inline

    /** A `#tag` named [name], in place of the selection. */
    data class Tag(val name: String) : Inline
}
