package app.notekea.editor.domain

import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.seconds

/**
 * Tells when the file of the note open in the editor changes, disappears or comes back, checking size and date every
 * [POLL_INTERVAL]; what it holds now is for the editor to read. Told once when collection starts too: what changed
 * between the editor's read of the file and the first check would be told by nothing else.
 */
class ObserveNoteOnDiskUseCase(private val noteScanner: NoteScanner) {
    operator fun invoke(vaultPath: String, path: RelativePath): Flow<Unit> = flow {
        var known = noteScanner.stat(vaultPath, path)
        emit(Unit)

        while (true) {
            delay(POLL_INTERVAL)

            val current = noteScanner.stat(vaultPath, path)

            if (current == known) continue
            known = current
            emit(Unit)
        }
    }

    companion object {
        val POLL_INTERVAL = 1.seconds
    }
}
