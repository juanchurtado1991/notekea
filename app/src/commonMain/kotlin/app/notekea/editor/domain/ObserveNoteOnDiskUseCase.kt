package app.notekea.editor.domain

import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.seconds

/**
 * Watches the note open in the editor and reports when its file changes or disappears, checking size and date every
 * [POLL_INTERVAL] and reading the text only when they change. The first report is the first change after collection
 * starts.
 */
class ObserveNoteOnDiskUseCase(
    private val noteScanner: NoteScanner,
    private val noteContentStore: NoteContentStore
) {
    operator fun invoke(vaultPath: String, path: RelativePath): Flow<NoteDiskChange> = flow {
        var known = noteScanner.stat(vaultPath, path)

        while (true) {
            delay(POLL_INTERVAL)

            val current = noteScanner.stat(vaultPath, path)

            if (current == known) continue
            known = current

            if (current == null) {
                emit(NoteDiskChange.Deleted)
            } else {
                noteContentStore
                    .read(
                        vaultPath,
                        path
                    )?.let { emit(NoteDiskChange.Changed(it)) }
            }
        }
    }

    companion object {
        val POLL_INTERVAL = 1.seconds
    }
}
