package app.notekea.charts.domain

/** How a box is drawn, by its use in a flowchart: a step, a start or end, a decision, or a note. */
enum class ChartShape(val written: String) {
    BOX(written = "rectangle"),
    ROUNDED(written = "rounded"),
    DIAMOND(written = "diamond"),
    ELLIPSE(written = "ellipse");

    companion object {
        /** The shape [written] in a file; a box for none, or for a shape another app wrote. */
        fun of(written: String?): ChartShape = entries.firstOrNull { shape ->
            shape.written == written
        } ?: BOX
    }
}
