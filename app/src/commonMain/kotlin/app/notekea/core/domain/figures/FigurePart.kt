package app.notekea.core.domain.figures

internal data class FigurePart(
    val written: String,
    val isNegative: Boolean,
    val range: IntRange,
    val unit: String?
)
