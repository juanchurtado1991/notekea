package app.notekea.editor.presentation.markdown

/**
 * A format, a link or an embedded file of a note's text, from [start] to [end] (exclusive), whose text is what is
 * between [contentStart] and [contentEnd]: the rest are its marks, which the editor hides and never leaves alone.
 */
data class MarkdownElement(
    val kind: HighlightKind,
    val start: Int,
    val contentStart: Int,
    val contentEnd: Int,
    val end: Int,
    val isEmbed: Boolean = false,
    val isFile: Boolean = false
) {
    val isLink: Boolean get() = kind == HighlightKind.LINK || kind == HighlightKind.WIKI_LINK

    /** Whether nothing of it is shown: a tag the note keeps for itself. */
    val isUnseen: Boolean get() = kind == HighlightKind.TAG

    /** Whether the cursor at its end is after it: a link is not typed into there, and what is unseen stays whole. */
    val isLeftWhole: Boolean get() = isLink || isUnseen

    val opening: IntRange get() = start until contentStart

    val closing: IntRange get() = contentEnd until end

    /** The same element in a text that starts [offset] characters before. */
    fun movedBy(offset: Int): MarkdownElement = copy(
        start = start + offset,
        contentStart = contentStart + offset,
        contentEnd = contentEnd + offset,
        end = end + offset
    )
}
