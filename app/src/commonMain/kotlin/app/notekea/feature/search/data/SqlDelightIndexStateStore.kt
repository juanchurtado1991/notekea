package app.notekea.feature.search.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.guarded
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.db.NotekeaDatabase
import app.notekea.feature.search.domain.index.IndexStateStore
import app.notekea.feature.search.domain.index.IndexedNote
import app.notekea.feature.search.domain.index.SkipReason
import co.touchlab.kermit.Logger
import kotlin.time.Instant
import kotlinx.coroutines.withContext

class SqlDelightIndexStateStore(database: NotekeaDatabase, private val dispatchers: AppDispatchers) : IndexStateStore {
    private val logger = Logger.withTag(LOG_TAG)
    private val queries = database.noteIndexStateQueries

    override suspend fun read(vaultPath: String): List<IndexedNote> = withContext(dispatchers.io) {
        guarded(logger, FAILED_MESSAGE, emptyList()) {
            queries
                .selectStates(vault = vaultPath)
                .executeAsList()
                .map { row ->
                    IndexedNote(
                        NoteFile(
                            RelativePath(row.path),
                            row.size,
                            row.modified_at?.let {
                                Instant.fromEpochMilliseconds(it)
                            }
                        ),
                        row.content_hash,
                        row.version,
                        SkipReason.entries.find { it.name == row.skip_reason }
                    )
                }
        }
    }

    override suspend fun save(vaultPath: String, note: IndexedNote) = withContext(dispatchers.io) {
        guarded<Unit>(logger, FAILED_MESSAGE, Unit) {
            queries.upsertState(
                vaultPath,
                note.file.path.value,
                note.contentHash,
                note.file.size,
                note.file.modifiedAt?.toEpochMilliseconds(),
                note.version,
                note.skipReason?.name
            )
        }
    }

    override suspend fun delete(vaultPath: String, path: RelativePath) = withContext(dispatchers.io) {
        guarded<Unit>(logger, FAILED_MESSAGE, Unit) { queries.deleteState(vaultPath, path.value) }
    }

    override suspend fun clear(vaultPath: String): Boolean = withContext(dispatchers.io) {
        guarded(logger, FAILED_MESSAGE, false) {
            queries.deleteVault(vaultPath)
            true
        }
    }

    companion object {
        private const val LOG_TAG = "IndexStateStore"
        private const val FAILED_MESSAGE = "Index state unavailable; notes will be indexed again"
    }
}
