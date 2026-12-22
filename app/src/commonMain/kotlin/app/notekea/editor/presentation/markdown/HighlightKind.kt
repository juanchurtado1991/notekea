package app.notekea.editor.presentation.markdown

/**
 * What a stretch of a note's Markdown is, for highlighting. [SYNTAX] is a mark the editor hides; [MARKER] is a line's
 * own mark, which a list shows as a dot, a number or a box.
 */
enum class HighlightKind {
    BOLD,
    CALLOUT_TITLE,
    CODE_BLOCK,
    CODE_INLINE,
    HEADING_1,
    HEADING_2,
    HEADING_3,
    HEADING_4,
    HEADING_5,
    HEADING_6,
    HIGHLIGHT,
    ITALIC,
    LINK,
    MARKER,
    STRIKETHROUGH,
    SYNTAX,
    TAG,
    WIKI_LINK;

    /** Whether it is a format with the same mark at each end (`**`), which a line break ends. */
    val isFormat: Boolean
        get() = when (this) {
            BOLD, CODE_INLINE, HIGHLIGHT, ITALIC, STRIKETHROUGH -> true
            else -> false
        }

    companion object {
        /** The headings, largest first. */
        val HEADINGS = listOf(HEADING_1, HEADING_2, HEADING_3, HEADING_4, HEADING_5, HEADING_6)
    }
}
