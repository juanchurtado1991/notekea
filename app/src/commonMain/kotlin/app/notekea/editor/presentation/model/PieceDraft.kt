package app.notekea.editor.presentation.model

import app.notekea.editor.domain.PieceContent

data class PieceDraft(
    val content: PieceContent,
    val range: IntRange? = null,
    val written: String = ""
)
