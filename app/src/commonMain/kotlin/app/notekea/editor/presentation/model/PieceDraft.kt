package app.notekea.editor.presentation.model

import app.notekea.editor.domain.PieceContent

/**
 * A code block, query, link or video title being edited in its dialog; a null [range] is a new piece, which goes where
 * the cursor was. While the quick switcher picks a link's note, it holds the dialog's place.
 */
data class PieceDraft(
    val content: PieceContent,
    val range: IntRange? = null,
    val written: String = ""
)
