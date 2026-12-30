package app.notekea.feature.editor.presentation.model

data class CardDraft(
    val answer: String,
    val question: String = "",
    val range: IntRange? = null,
    val written: String = "",
    val isGone: Boolean = false
) {
    val isNew: Boolean get() = range == null
}
