package app.notekea.charts.domain

/** A side of a box an arrow leaves or reaches, as JSON Canvas writes it. */
enum class ChartSide(val written: String) {
    TOP(written = "top"),
    RIGHT(written = "right"),
    BOTTOM(written = "bottom"),
    LEFT(written = "left");

    companion object {
        /** The side [written] in a file; none for none, or for one another app wrote. */
        fun of(written: String?): ChartSide? = entries.firstOrNull { it.written == written }
    }
}
