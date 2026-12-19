package app.notekea.editor.presentation.model

import app.notekea.editor.domain.PieceContent

/**
 * A code block, a query, a link or a video's title being edited in its dialog: [content] as it was, and the [range] of
 * the text it was [written] in; a null range is a new one, which goes where the cursor was. While [isPickingNote] the
 * quick switcher has the dialog's place, to choose the note a link leads to.
 */
data class PieceDraft(
    val content: PieceContent,
    val range: IntRange? = null,
    val written: String = "",
    val isPickingNote: Boolean = false
)
