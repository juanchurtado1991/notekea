package app.notekea.shell.data.chat

import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.domain.ChartScript
import app.notekea.chat.domain.actions.ChartPlace
import app.notekea.chat.domain.writing.ChartMaker
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.freePathOf

/**
 * The chat's [ChartMaker], made of the charts feature: the script laid out and written as JSON Canvas, under its
 * name; a chart the chat drew under it is read as it is, so drawing it again changes it.
 */
class ChartsForChat(
    private val codec: ChartCodec,
    private val contentStore: NoteContentStore,
    private val files: NoteFileOperations
) : ChartMaker {
    override fun fileOf(script: String): String? = ChartScript.chartOf(script = script)?.let {
        codec.write(chart = it)
    }

    // A chart of that name the person drew, or a file that cannot be read, is left alone: the chart takes a free name.
    override suspend fun placeOf(
        vaultPath: String,
        folder: RelativePath,
        baseName: String,
        drawn: Set<RelativePath>
    ): ChartPlace {
        val path = folder.child(name = baseName + ChartFile.EXTENSION)
        val read = contentStore.readText(vaultPath = vaultPath, path = path)
        val isDrawn = read is Outcome.Success && path in drawn
        if (isDrawn) return ChartPlace(path = path, before = read.value)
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
