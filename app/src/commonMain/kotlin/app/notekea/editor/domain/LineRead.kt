package app.notekea.editor.domain

internal data class LineRead(
    val opensBlock: Boolean = false,
    val hasContent: Boolean = false,
    val isAfterBlank: Boolean = false,
    val isAfterCard: Boolean = false,
    val isAfterAlone: Boolean = false,
    val isAfterHeading: Boolean = false,
    val isFenceAlone: Boolean = false
)
