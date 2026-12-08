package app.notekea.chat.domain.plan

import app.notekea.core.notes.domain.RelativePath

/** Charts the chat makes: a file from what it writes of one (steps, and arrows `A -> B: label`), and where it goes. */
interface ChartMaker {
    /** The chart's file; null when [script] has no step. */
    fun fileOf(script: String): String?

    /**
     * Where a chart named [baseName] goes in [folder]: that name, with the chart there when one has it, so the same
     * chart drawn again is that chart changed ("improve the chart" made "FODA 1", the dogfood round of 2026-12-07).
     */
    suspend fun placeOf(vaultPath: String, folder: RelativePath, baseName: String): ChartPlace
}
