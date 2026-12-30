package app.notekea.core.notes.domain

object ChartFile {
    const val EXTENSION = ".canvas"
    const val EMPTY = "{\"nodes\":[],\"edges\":[]}"

    val FOLDER = RelativePath("charts")

    fun nameOf(chart: RelativePath): String = withoutExtension(chart.name)

    fun withoutExtension(text: String): String =
        if (RelativePath(text).isChart) text.dropLast(EXTENSION.length) else text
}
