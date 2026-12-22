package app.notekea.charts.domain

/**
 * How a box is drawn, by its use in a flowchart: a step, a start or end, a decision, a circle, data in or out, a
 * document, a database, a preparation, words alone, or a sticky note.
 */
enum class ChartShape(val written: String) {
    BOX("rectangle"),
    ROUNDED("rounded"),
    DIAMOND("diamond"),
    ELLIPSE("ellipse"),
    DATA("parallelogram"),
    DOCUMENT("document"),
    DATABASE("cylinder"),
    PREPARATION("hexagon"),
    SUBPROCESS("predefined-process"),
    TRIANGLE("triangle"),
    TEXT("text"),
    STICKY("sticky");

    companion object {
        /** The shape [written] in a file; a box for none, or for a shape another app wrote. */
        fun of(written: String?): ChartShape = entries.firstOrNull { shape ->
            shape.written == written
        } ?: BOX
    }
}
