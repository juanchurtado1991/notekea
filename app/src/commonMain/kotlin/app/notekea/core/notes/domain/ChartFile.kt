package app.notekea.core.notes.domain

/**
 * A chart's file: JSON Canvas, the format Obsidian writes, named `.canvas`; a new one starts with nothing in it and
 * goes in the vault's [FOLDER], made by hand, from a note or by the chat (the developer, 2026-12-14).
 */
object ChartFile {
    const val EXTENSION = ".canvas"
    const val EMPTY = "{\"nodes\":[],\"edges\":[]}"

    val FOLDER = RelativePath(value = "charts")
}
