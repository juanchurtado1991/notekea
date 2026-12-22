package app.notekea.core.notes.domain

/** A chart's file: JSON Canvas, as Obsidian writes it; new ones go in [FOLDER]. */
object ChartFile {
    const val EXTENSION = ".canvas"
    const val EMPTY = "{\"nodes\":[],\"edges\":[]}"

    val FOLDER = RelativePath("charts")

    /** The name [chart] is shown by. */
    fun nameOf(chart: RelativePath): String = withoutExtension(chart.name)

    /** [text], a chart's name or path, without its extension in any case. */
    fun withoutExtension(text: String): String =
        if (RelativePath(text).isChart) text.dropLast(EXTENSION.length) else text
}
