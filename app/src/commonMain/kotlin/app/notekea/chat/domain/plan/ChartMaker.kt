package app.notekea.chat.domain.plan

import app.notekea.core.notes.domain.RelativePath

/** Charts the chat makes: a file from what it writes of one (steps, and arrows `A -> B: label`), and where it goes. */
interface ChartMaker {
    /** The chart's file; null when [script] has no step. */
    fun fileOf(script: String): String?

    /** Where a chart named [baseName] goes in [folder]: that name, or the first free one after it ("Flow 1"). */
    suspend fun pathOf(vaultPath: String, folder: RelativePath, baseName: String): RelativePath
}
