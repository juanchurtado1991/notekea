package app.notekea.search.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.data.isDatabaseFailure
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.db.NotekeaDatabase
import app.notekea.search.domain.IndexStateStore
import app.notekea.search.domain.IndexedNote
import app.notekea.search.domain.SkipReason
import co.touchlab.kermit.Logger
import kotlinx.coroutines.withContext
import kotlin.time.Instant

/**
 * [IndexStateStore] on SQLDelight, in the app's database. A database error only costs time: reading answers as empty
 * (the notes are indexed again) and a failed write is skipped, both logged without note content.
 */
class SqlDelightIndexStateStore(
    database: NotekeaDatabase,
    private val dispatchers: AppDispatchers
) : IndexStateStore {
    private val logger = Logger.withTag(LOG_TAG)
    private val queries = database.noteIndexStateQueries

    override suspend fun read(vaultPath: String): List<IndexedNote> = withContext(
        dispatchers.io
    ) {
        guarded(emptyList()) {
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

    override suspend fun save(
        vaultPath: String,
        note: IndexedNote
    ) = withContext(dispatchers.io) {
        guarded<Unit>(Unit) {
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

    override suspend fun delete(
        vaultPath: String,
        path: RelativePath
    ) = withContext(dispatchers.io) {
        guarded<Unit>(Unit) { queries.deleteState(vaultPath, path.value) }
    }

    override suspend fun clear(vaultPath: String): Boolean = withContext(dispatchers.io) {
        guarded(false) {
            queries.deleteVault(vaultPath)
            true
        }
    }

    private fun <T> guarded(fallback: T, block: () -> T): T = try {
        block()
    } catch (exception: Exception) {
        if (!isDatabaseFailure(exception)) throw exception
        logger.w(exception) { FAILED_MESSAGE }
        fallback
    }

    companion object {
        private const val LOG_TAG = "IndexStateStore"
        private const val FAILED_MESSAGE = "Index state unavailable; notes will be indexed again"
    }
}
