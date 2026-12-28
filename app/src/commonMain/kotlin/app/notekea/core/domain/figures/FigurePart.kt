package app.notekea.core.domain.figures

/**
 * A figure of a text before it is read: as [written], whether a minus is before it, the currency or percent sign beside
 * it ([unit]), and where it stands with them.
 */
internal data class FigurePart(
    val written: String,
    val isNegative: Boolean,
    val range: IntRange,
    val unit: String?
)
