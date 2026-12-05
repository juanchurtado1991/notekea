package app.notekea.shell.data.chat

import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.domain.ChartScript
import app.notekea.chat.domain.plan.ChartMaker
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.freePathOf

/**
 * The chat's [ChartMaker], made of the charts feature: the script laid out, written as JSON Canvas, under a name no
 * file of the vault has, so a chart the person confirms never fails on one already there.
 */
class ChartsForChat(
    private val codec: ChartCodec,
    private val files: NoteFileOperations
) : ChartMaker {
    override fun fileOf(script: String): String? = ChartScript.chartOf(script = script)?.let {
        codec.write(chart = it)
    }

    override suspend fun pathOf(
        vaultPath: String,
        folder: RelativePath,
        baseName: String
    ): RelativePath = freePathOf(
        noteFileOperations = files,
        vaultPath = vaultPath,
        folder = folder,
        baseName = baseName,
        extension = ChartFile.EXTENSION
    )
}
