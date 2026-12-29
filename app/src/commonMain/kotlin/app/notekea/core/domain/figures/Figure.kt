package app.notekea.core.domain.figures

/**
 * A figure read: its [value] with its sign, the currency or percent sign beside it ([unit]), and whether it
 * [isUnclear], its mark for thousands or for decimals with nothing in its text to tell which.
 */
internal data class Figure(
    val written: String,
    val value: Double,
    val isUnclear: Boolean,
    val range: IntRange,
    val unit: String?
) {
    companion object {
        /** A figure whose [value] is known, with no text around it. */
        fun of(written: String, value: Double): Figure = Figure(written, value, false, written.indices, null)
    }
}
