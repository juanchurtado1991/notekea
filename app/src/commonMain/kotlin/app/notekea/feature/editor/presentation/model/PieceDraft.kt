package app.notekea.feature.editor.presentation.model

import app.notekea.feature.editor.domain.blocks.PieceContent

data class PieceDraft(
    val content: PieceContent,
    val range: IntRange? = null,
    val written: String = "",
    val isGone: Boolean = false
)
