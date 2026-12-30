package app.notekea.feature.charts.domain

interface ChartCodec {
    fun read(json: String): Chart?

    fun write(chart: Chart): String
}
