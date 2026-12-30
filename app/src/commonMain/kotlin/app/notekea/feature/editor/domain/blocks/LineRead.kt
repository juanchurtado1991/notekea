package app.notekea.feature.editor.domain.blocks

internal data class LineRead(
    val opensBlock: Boolean = false,
    val hasContent: Boolean = false,
    val isAfterBlank: Boolean = false,
    val isAfterCard: Boolean = false,
    val isAfterAlone: Boolean = false,
    val isAfterHeading: Boolean = false,
    val isFenceAlone: Boolean = false
)
