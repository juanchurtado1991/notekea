package app.notekea.core.notes.domain

/** A chart's file: JSON Canvas, the format Obsidian writes, named `.canvas`; a new one starts with nothing in it. */
object ChartFile {
    const val EXTENSION = ".canvas"
    const val NEW_NAME = "Chart"
    const val EMPTY = "{\"nodes\":[],\"edges\":[]}"
}
