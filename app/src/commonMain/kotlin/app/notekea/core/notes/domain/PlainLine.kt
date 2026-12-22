package app.notekea.core.notes.domain

/** [ranges] are the highlights in the plain text. */
data class PlainLine(
    val text: String,
    val ranges: List<IntRange>
)
