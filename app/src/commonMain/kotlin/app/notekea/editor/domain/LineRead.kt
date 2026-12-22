package app.notekea.editor.domain

/** What [BlockReader] knows after a line: whether a block starts there, and the state that decides the next. */
internal data class LineRead(
    val opensBlock: Boolean = false,
    val hasContent: Boolean = false,
    val isAfterBlank: Boolean = false,
    val isAfterCard: Boolean = false,
    // After a file's line, a divider, a study card or a code block's end, which are blocks of their own.
    val isAfterAlone: Boolean = false,
    val isAfterHeading: Boolean = false,
    val isFenceAlone: Boolean = false
)
