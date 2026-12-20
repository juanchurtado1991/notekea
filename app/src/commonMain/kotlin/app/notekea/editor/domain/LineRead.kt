package app.notekea.editor.domain

/** What [BlockReader] knows after a line of a note: whether a block starts there, and what decides it for the next. */
internal data class LineRead(
    val opensBlock: Boolean = false,
    val hasContent: Boolean = false,
    val isAfterBlank: Boolean = false,
    val isAfterCard: Boolean = false,
    // After a file's line, a divider, a study card or a code block's end, which are blocks of their own.
    val isAfterAlone: Boolean = false,
    val isAfterHeading: Boolean = false,
    val isFenceAlone: Boolean = false,
    // In a list item or a quote ([MarkdownBlocks.isInItemOrQuote]): dashes under it are a divider, never a title.
    val isInItemOrQuote: Boolean = false
)
