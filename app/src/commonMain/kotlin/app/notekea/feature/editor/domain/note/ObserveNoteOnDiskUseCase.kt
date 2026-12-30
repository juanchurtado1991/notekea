package app.notekea.feature.editor.domain.note

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteScanner
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Emits once when collection starts too: changes between the editor's read and the first check would otherwise be
 * missed.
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
