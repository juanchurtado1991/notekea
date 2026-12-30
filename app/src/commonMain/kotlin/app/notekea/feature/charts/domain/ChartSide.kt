package app.notekea.feature.charts.domain

enum class ChartSide(val written: String) {
    TOP("top"),
    RIGHT("right"),
    BOTTOM("bottom"),
    LEFT("left");

    companion object {
        fun of(written: String?): ChartSide? = entries.firstOrNull { it.written == written }
    }
}
