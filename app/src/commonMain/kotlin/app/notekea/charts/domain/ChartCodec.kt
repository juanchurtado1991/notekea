package app.notekea.charts.domain

/** A chart read from and written to the text of its `.canvas` file (JSON Canvas 1.0). */
interface ChartCodec {
    /** The chart [json] holds; null when it is no JSON Canvas. An empty file is an empty chart. */
    fun read(json: String): Chart?

    fun write(chart: Chart): String
}
