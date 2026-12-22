package app.notekea.tree.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.data.isDatabaseFailure
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.db.NotekeaDatabase
import app.notekea.db.SelectTasks
import app.notekea.tree.domain.NoteMetadataCache
import co.touchlab.kermit.Logger
import kotlinx.coroutines.withContext
import kotlin.time.Instant

/**
 * [NoteMetadataCache] on SQLDelight, in the app's database (never inside the vault). Dates are stored as epoch
 * milliseconds. A database error only costs speed: reading answers as empty and a failed update is skipped, both
 * logged without note content, and the notes are read from disk again.
 */
class SqlDelightNoteMetadataCache(
    private val database: NotekeaDatabase,
    private val dispatchers: AppDispatchers
) : NoteMetadataCache {
    private val logger = Logger.withTag(LOG_TAG)
    private val queries = database.noteCacheQueries
    private val codec = CachedPropertyCodec()
    private val momentFormat = MomentFormat()

    override suspend fun read(vaultPath: String): List<NoteEntry> = withContext(
        dispatchers.io
    ) {
        guarded(emptyList(), READ_FAILED) {
            // One transaction: the six reads share a connection and see the same snapshot.
            queries.transactionWithResult { readNotes(vaultPath) }
        }
    }

    private fun readNotes(vaultPath: String): List<NoteEntry> {
        val tags = queries
            .selectTags(vault = vaultPath)
            .executeAsList()
            .groupBy({ it.path }, { it.tag })

        val aliases = queries
            .selectAliases(vault = vaultPath)
            .executeAsList()
            .groupBy({ it.path }, { it.alias })

        val textTags = queries
            .selectTextTags(vault = vaultPath)
            .executeAsList()
            .groupBy({ it.path }, { it.tag })

        val properties = queries
            .selectProperties(vault = vaultPath)
            .executeAsList()
            .groupBy({ it.path }, {
                codec.decode(it.property_, it.type, it.value_)
            })

        val tasks = queries
            .selectTasks(vault = vaultPath)
            .executeAsList()
            .groupBy({ it.path }, ::taskOf)

        return queries
            .selectNotes(vault = vaultPath)
            .executeAsList()
            .map { row ->
                NoteEntry(
                    NoteFile(
                        RelativePath(row.path),
                        row.size,
                        row.modified_at?.let {
                            Instant.fromEpochMilliseconds(it)
                        }
                    ),
                    NoteMetadata(
                        tags[row.path].orEmpty(),
                        aliases[row.path].orEmpty(),
                        row.title,
                        textTags[row.path].orEmpty(),
                        properties[row.path].orEmpty(),
                        tasks[row.path].orEmpty()
                    )
                )
            }
    }

    override suspend fun update(
        vaultPath: String,
        upserted: List<NoteEntry>,
        removed: List<RelativePath>
    ) = withContext(dispatchers.io) {
        guarded(Unit, UPDATE_FAILED) {
            database.transaction {
                removed.forEach { delete(vaultPath, it.value) }
                upserted.forEach { upsert(vaultPath, it) }
            }
        }
    }

    private fun delete(vaultPath: String, path: String) {
        queries.deleteNote(vaultPath, path)
        queries.deleteTags(vaultPath, path)
        queries.deleteAliases(vaultPath, path)
        queries.deleteTextTags(vaultPath, path)
        queries.deleteProperties(vaultPath, path)
        queries.deleteTasks(vaultPath, path)
    }

    private fun <T> guarded(fallback: T, failureMessage: String, block: () -> T): T = try {
        block()
    } catch (exception: Exception) {
        if (!isDatabaseFailure(exception)) throw exception
        logger.w(exception) { failureMessage }
        fallback
    }

    private fun upsert(vaultPath: String, entry: NoteEntry) {
        val path = entry.file.path.value

        delete(vaultPath, path)

        queries.upsertNote(
            vaultPath,
            path,
            entry.file.size,
            entry.file.modifiedAt?.toEpochMilliseconds(),
            entry.metadata.title
        )

        entry.metadata.tags.forEachIndexed { index, tag ->
            queries.insertTag(
                vaultPath,
                path,
                index.toLong(),
                tag
            )
        }

        entry.metadata.aliases.forEachIndexed { index, alias ->
            queries.insertAlias(
                vaultPath,
                path,
                index.toLong(),
                alias
            )
        }

        entry.metadata.textTags.forEachIndexed { index, tag ->
            queries.insertTextTag(
                vaultPath,
                path,
                index.toLong(),
                tag
            )
        }

        entry.metadata.properties.forEachIndexed { index, property ->
            val (type, value) = codec.encode(property.value)
            queries.insertProperty(vaultPath, path, index.toLong(), property.key, type, value)
        }

        insertTasks(vaultPath, path, entry.metadata.tasks)
    }

    private fun insertTasks(vaultPath: String, path: String, tasks: List<NoteTask>) {
        tasks.forEachIndexed { index, task ->
            queries.insertTask(
                vaultPath,
                path,
                index.toLong(),
                task.stateIndex.toLong(),
                task.endIndex.toLong(),
                task.text,
                task.isDone,
                task.heading,
                task.date?.let {
                    momentFormat.format(LocalMoment(it), MomentFormat.ISO_DATE)
                }
            )
        }
    }

    private fun taskOf(row: SelectTasks) = NoteTask(
        row.state_index.toInt(),
        row.end_index.toInt(),
        row.text,
        row.is_done,
        row.heading,
        row.date?.let { momentFormat.parseDate(it, MomentFormat.ISO_DATE) }
    )

    companion object {
        private const val LOG_TAG = "NoteMetadataCache"
        private const val READ_FAILED = "Note cache unreadable; reading the notes from disk"
        private const val UPDATE_FAILED = "Note cache update failed; it will be refreshed on the next scan"
    }
}
