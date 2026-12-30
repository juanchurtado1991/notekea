package app.notekea.feature.charts.domain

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
        fun of(written: String?): ChartShape = entries.firstOrNull { shape ->
            shape.written == written
        } ?: BOX
    }
}
