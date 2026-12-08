package app.notekea.shell.data.chat

import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.domain.ChartScript
import app.notekea.chat.domain.plan.ChartMaker
import app.notekea.chat.domain.plan.ChartPlace
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.RelativePath

/**
 * The chat's [ChartMaker], made of the charts feature: the script laid out and written as JSON Canvas, under its
 * name, the chart of that name read as it is when there is one, so drawing it again changes it.
 */
class ChartsForChat(
    private val codec: ChartCodec,
    private val contentStore: NoteContentStore
) : ChartMaker {
    override fun fileOf(script: String): String? = ChartScript.chartOf(script = script)?.let {
        codec.write(chart = it)
    }

    override suspend fun placeOf(
        vaultPath: String,
        folder: RelativePath,
        baseName: String
    ): ChartPlace {
        val path = folder.child(name = baseName + ChartFile.EXTENSION)

        return ChartPlace(
            path = path,
            before = contentStore.read(vaultPath = vaultPath, path = path)
        )
    }
}
