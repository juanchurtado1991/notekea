package app.notekea.charts.domain

interface ChartCodec {
    fun read(json: String): Chart?

    fun write(chart: Chart): String
}
