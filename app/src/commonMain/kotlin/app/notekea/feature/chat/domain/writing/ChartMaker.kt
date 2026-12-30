package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ChartPlace

interface ChartMaker {
    fun fileOf(script: String): String?

    suspend fun placeOf(
        vaultPath: String,
        folder: RelativePath,
        baseName: String,
        drawn: Set<RelativePath>
    ): ChartPlace
}
