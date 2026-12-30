package app.notekea.shell.data.chat

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.freePathOf
import app.notekea.feature.charts.domain.ChartCodec
import app.notekea.feature.charts.domain.ChartScript
import app.notekea.feature.chat.domain.actions.ChartPlace
import app.notekea.feature.chat.domain.writing.ChartMaker

class ChartsForChat(
    private val codec: ChartCodec,
    private val contentStore: NoteContentStore,
    private val files: NoteFileOperations
) : ChartMaker {
    override fun fileOf(script: String): String? = ChartScript.chartOf(script)?.let {
        codec.write(it)
    }

    override suspend fun placeOf(
        vaultPath: String,
        folder: RelativePath,
        baseName: String,
        drawn: Set<RelativePath>
    ): ChartPlace {
        val path = files.placeOf(vaultPath, folder).child(baseName + ChartFile.EXTENSION)
        val read = contentStore.readText(vaultPath, path)
        val isDrawn = read is Outcome.Success && path in drawn
        if (isDrawn) return ChartPlace(path, read.value)
        val isMissing = (read as? Outcome.Failure)?.error is NotesError.EntryMissing
        val free = if (isMissing) path else freeOf(vaultPath, folder, baseName)
        return ChartPlace(free)
    }

    private suspend fun freeOf(
        vaultPath: String,
        folder: RelativePath,
        baseName: String
    ): RelativePath = freePathOf(
        files,
        vaultPath,
        folder,
        baseName,
        ChartFile.EXTENSION
    )
}
