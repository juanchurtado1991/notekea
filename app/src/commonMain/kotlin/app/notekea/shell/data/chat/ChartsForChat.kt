package app.notekea.shell.data.chat

import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.domain.ChartScript
import app.notekea.chat.domain.plan.ChartMaker
import app.notekea.chat.domain.plan.ChartPlace
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.freePathOf

/**
 * The chat's [ChartMaker], made of the charts feature: the script laid out and written as JSON Canvas, under its
 * name, the chart of that name read as it is when there is one, so drawing it again changes it.
 */
class ChartsForChat(
    private val codec: ChartCodec,
    private val contentStore: NoteContentStore,
    private val files: NoteFileOperations
) : ChartMaker {
    override fun fileOf(script: String): String? = ChartScript.chartOf(script = script)?.let {
        codec.write(chart = it)
    }

    // A file of that name that cannot be read (a folder, no text) is left alone: the chart takes a free name.
    override suspend fun placeOf(
        vaultPath: String,
        folder: RelativePath,
        baseName: String
    ): ChartPlace {
        val path = folder.child(name = baseName + ChartFile.EXTENSION)
        val read = contentStore.readText(vaultPath = vaultPath, path = path)
        if (read is Outcome.Success) return ChartPlace(path = path, before = read.value)
        val isMissing = (read as? Outcome.Failure)?.error is NotesError.EntryMissing
        val free = if (isMissing) path else freeOf(vaultPath, folder, baseName)
        return ChartPlace(path = free)
    }

    private suspend fun freeOf(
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
