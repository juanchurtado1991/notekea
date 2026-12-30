package app.notekea.feature.editor.presentation.markdown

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

    val isFormat: Boolean
        get() = when (this) {
            BOLD, CODE_INLINE, HIGHLIGHT, ITALIC, STRIKETHROUGH -> true
            else -> false
        }

    companion object {
        val HEADINGS = listOf(HEADING_1, HEADING_2, HEADING_3, HEADING_4, HEADING_5, HEADING_6)
    }
}
