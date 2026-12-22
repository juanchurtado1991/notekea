package app.notekea.search.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.db.NotekeaDatabase
import app.notekea.search.domain.IndexedNote
import app.notekea.search.domain.SkipReason
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

/** What the search index holds of each note, in the app's database, per vault. */
class SqlDelightIndexStateStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val driver = JdbcSqliteDriver(url = JdbcSqliteDriver.IN_MEMORY).also {
        NotekeaDatabase.Schema.create(it)
    }
    private val store = SqlDelightIndexStateStore(
        NotekeaDatabase(driver),
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `a bug is not taken for a broken database`() = runTest(testDispatcher) {
        val buggy = object : SqlDriver by driver {
            override fun <R> executeQuery(
                identifier: Int?,
                sql: String,
                mapper: (SqlCursor) -> QueryResult<R>,
                parameters: Int,
                binders: (SqlPreparedStatement.() -> Unit)?
            ): QueryResult<R> = error("a bug")
        }

        val store = SqlDelightIndexStateStore(
            NotekeaDatabase(buggy),
            FakeAppDispatchers(testDispatcher)
        )

        assertFailsWith<IllegalStateException> { store.read(NOTES) }
    }

    @Test
    fun `a saved note comes back as saved, replaced by a later save, per vault`() = runTest(
        testDispatcher
    ) {
        store.save(NOTES, AREPAS)

        store.save(
            NOTES,
            AREPAS.copy(contentHash = "new")
        )

        store.save(WORK, UNKNOWN)

        assertEquals(
            listOf(listOf(AREPAS.copy(contentHash = "new")), listOf(UNKNOWN)),
            listOf(store.read(NOTES), store.read(WORK))
        )
    }

    @Test
    fun `a note left out comes back with its reason`() = runTest(testDispatcher) {
        val leftOut = AREPAS.copy(skipReason = SkipReason.TOO_LONG)

        store.save(NOTES, leftOut)

        assertEquals(
            listOf(leftOut),
            store.read(NOTES)
        )
    }

    @Test
    fun `a deleted note is forgotten, and clearing forgets the vault's notes only`() = runTest(
        testDispatcher
    ) {
        store.save(NOTES, AREPAS)

        store.save(NOTES, UNKNOWN)

        store.save(WORK, AREPAS)

        store.delete(NOTES, AREPAS.file.path)

        val afterDelete = store.read(NOTES)
        store.clear(NOTES)

        assertEquals(
            listOf(listOf(UNKNOWN), emptyList(), listOf(AREPAS)),
            listOf(
                afterDelete,
                store.read(NOTES),
                store.read(WORK)
            )
        )
    }

    private companion object {
        const val NOTES = "/home/ana/Notes"
        const val WORK = "/home/ana/Work"
        val AREPAS = IndexedNote(
            NoteFile(
                RelativePath("Recipes/Arepas.md"),
                120,
                Instant.fromEpochMilliseconds(1_762_164_000_000)
            ),
            "abc",
            "v1"
        )
        val UNKNOWN = IndexedNote(
            NoteFile(
                RelativePath("Unknown.md"),
                null,
                null
            ),
            "def",
            "v1"
        )
    }
}
