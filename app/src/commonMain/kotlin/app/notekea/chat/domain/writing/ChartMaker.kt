package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ChartPlace
import app.notekea.core.notes.domain.RelativePath

/** Charts the chat makes: a file from what it writes of one (steps, and arrows `A -> B: label`), and where it goes. */
interface ChartMaker {
    /** The chart's file; null when [script] has no step. */
    fun fileOf(script: String): String?

    /**
     * Where a chart named [baseName] goes in [folder]: a chart the chat [drawn] there is changed, drawn again; any
     * other file of that name is left alone and the chart takes the first free name after it.
     */
    suspend fun placeOf(
        vaultPath: String,
        folder: RelativePath,
        baseName: String,
        drawn: Set<RelativePath>
    ): ChartPlace
}
