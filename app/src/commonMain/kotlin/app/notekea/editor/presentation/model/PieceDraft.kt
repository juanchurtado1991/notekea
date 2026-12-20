package app.notekea.editor.presentation.model

import app.notekea.editor.domain.PieceContent

/**
 * A code block, a query, a link or a video's title being edited in its dialog: [content] as it was, and the [range] of
 * the text it was [written] in; a null range is a new one, which goes where the cursor was. While the quick switcher
 * picks the note a link leads to ([PickerPurpose.PIECE_LINK]), it has the dialog's place.
 */
data class PieceDraft(
    val content: PieceContent,
    val range: IntRange? = null,
    val written: String = ""
)
