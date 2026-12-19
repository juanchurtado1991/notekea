package app.notekea.editor.presentation.model

/**
 * The study card in its dialog: a new one, its answer filled with the selection ([answer]), or the one at [range] of
 * the note, whose line is [written].
 */
data class CardDraft(
    val answer: String,
    val question: String = "",
    val range: IntRange? = null,
    val written: String = ""
) {
    val isNew: Boolean get() = range == null
}
