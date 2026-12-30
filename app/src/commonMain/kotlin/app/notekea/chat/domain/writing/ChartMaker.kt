package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ChartPlace
import app.notekea.core.notes.domain.RelativePath

interface ChartMaker {
    fun fileOf(script: String): String?

    suspend fun placeOf(
        vaultPath: String,
        folder: RelativePath,
        baseName: String,
        drawn: Set<RelativePath>
    ): ChartPlace
}
