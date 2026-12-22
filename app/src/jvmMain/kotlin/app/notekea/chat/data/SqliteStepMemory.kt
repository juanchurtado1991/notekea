package app.notekea.chat.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.notekea.chat.domain.context.StepChunk
import app.notekea.chat.domain.context.StepMemory
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The turn's steps kept in SQLite (`docs/agent-loop.md`, "A memory of the turn's steps"): a full-text table in memory,
 * never in a file, as it only holds what a turn found while it runs; ranked by BM25 against what the task needs, in a
 * table of its own.
 */
class SqliteStepMemory : StepMemory {
    private val lock = Mutex()

    // A table a turn: BM25 weighs a word by its whole table, so turns side by side (the evaluation's four at once)
    // would rank each other's parts differently from one run to the next.
    private val tables = mutableMapOf<String, SqlDriver>()

    override suspend fun keep(space: String, entry: Int, chunks: List<String>) = lock.withLock {
        val driver = tables.getOrPut(space) { newTable() }

        chunks.forEachIndexed { index, text ->
            driver.execute(null, INSERT, 3) {
                bindLong(0, entry.toLong())
                bindLong(1, index.toLong())
                bindString(2, text)
            }
        }
    }

    override suspend fun ranked(
        space: String,
        need: String,
        entries: Set<Int>,
        most: Int
    ): List<StepChunk> = lock.withLock {
        val match = matchOf(need) ?: return@withLock emptyList()
        val driver = tables[space] ?: return@withLock emptyList()

        val found = driver
            .executeQuery(
                null,
                RANKED,
                { cursor ->
                    val rows = mutableListOf<StepChunk>()

                    while (cursor.next().value) {
                        rows += StepChunk(
                            cursor.getLong(0)?.toInt() ?: 0,
                            cursor.getLong(1)?.toInt() ?: 0
                        )
                    }

                    QueryResult.Value(rows)
                },
                1
            ) { bindString(0, match) }
            .value

        found
            .filter {
                it.entry in entries
            }.take(most)
    }

    override suspend fun forget(space: String) = lock.withLock {
        tables.remove(space)?.close()
        Unit
    }

    private fun newTable(): SqlDriver = JdbcSqliteDriver(url = JdbcSqliteDriver.IN_MEMORY).also {
        it.execute(null, CREATE, 0)
    }

    // The need's words, any of them, a long one by its start: "memorizar" also matches "memorizing" and "memorize".
    private fun matchOf(need: String): String? = WORD
        .findAll(input = need.lowercase())
        .map { it.value }
        .filter {
            it.length >= SHORTEST_WORD && it !in COMMON
        }.distinct()
        .joinToString(separator = " OR ") { word ->
            if (word.length > LONG_WORD) "\"${word.dropLast(2)}\"*" else "\"$word\""
        }.ifEmpty { null }

    private companion object {
        const val SHORTEST_WORD = 3
        const val LONG_WORD = 6

        val WORD = Regex("[\\p{L}\\p{N}]+")

        // Words that say what to do with what is found, not what it is about.
        val COMMON = setOf(
            "the",
            "and",
            "for",
            "with",
            "what",
            "how",
            "make",
            "write",
            "note",
            "notes",
            "find",
            "look",
            "about",
            "into",
            "from",
            "that",
            "this",
            "these",
            "them",
            "add",
            "my",
            "una",
            "las",
            "los",
            "del",
            "con",
            "que",
            "para",
            "como",
            "cómo",
            "hazme",
            "haz",
            "nota",
            "notas",
            "busca",
            "sobre",
            "mis",
            "tus"
        )

        const val CREATE = "CREATE VIRTUAL TABLE step_chunk USING fts5(entry UNINDEXED, chunk UNINDEXED, text, " +
            "tokenize = 'unicode61 remove_diacritics 2')"

        const val INSERT = "INSERT INTO step_chunk (entry, chunk, text) VALUES (?, ?, ?)"

        // Parts that rank alike come in the order they were kept.
        const val RANKED =
            "SELECT entry, chunk FROM step_chunk WHERE step_chunk MATCH ? ORDER BY bm25(step_chunk), entry, chunk"
    }
}
