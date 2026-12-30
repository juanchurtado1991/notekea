package app.notekea.core.common.figures

internal data class Figure(
    val written: String,
    val value: Double,
    val isUnclear: Boolean,
    val range: IntRange,
    val unit: String?
) {
    companion object {
        fun of(written: String, value: Double): Figure = Figure(written, value, false, written.indices, null)
    }
}
