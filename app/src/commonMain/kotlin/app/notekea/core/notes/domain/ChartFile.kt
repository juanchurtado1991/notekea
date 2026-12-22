package app.notekea.core.notes.domain

/** A chart's file: JSON Canvas, as Obsidian writes it; new ones go in [FOLDER]. */
object ChartFile {
    const val EXTENSION = ".canvas"
    const val EMPTY = "{\"nodes\":[],\"edges\":[]}"

    val FOLDER = RelativePath("charts")
}
