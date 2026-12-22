package app.notekea.shell.presentation.workspace

import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.Job

/** The files on screen: each is [read] when it shows and again when it changes on disk, and no longer once hidden. */
internal class ShownFiles(
    private val fileOf: (RelativePath) -> NoteFile?,
    private val read: (RelativePath) -> Job
) {
    private val readings = mutableMapOf<RelativePath, Reading>()

    /** Exactly [paths] are on screen now. */
    fun show(paths: Set<RelativePath>) {
        (readings.keys - paths).forEach { readings.remove(it)?.job?.cancel() }

        paths.forEach { path ->
            val file = fileOf(path)
            val last = readings[path]

            if (last == null || last.file != file) {
                last?.job?.cancel()
                readings[path] = Reading(read(path), file)
            }
        }
    }

    private class Reading(val job: Job, val file: NoteFile?)
}
