package app.notekea.feature.search.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.platform.data.BuggyDriver
import app.notekea.db.NotekeaDatabase
import app.notekea.feature.search.domain.index.IndexedNote
import app.notekea.feature.search.domain.index.SkipReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class SqlDelightIndexStateStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val driver = JdbcSqliteDriver(url = JdbcSqliteDriver.IN_MEMORY).also {
        NotekeaDatabase.Schema.create(it)
    }
    private val store = SqlDelightIndexStateStore(NotekeaDatabase(driver), FakeAppDispatchers(testDispatcher))

    @Test
    fun `a bug is not taken for a broken database`() = runTest(testDispatcher) {
        val store = SqlDelightIndexStateStore(NotekeaDatabase(BuggyDriver(driver)), FakeAppDispatchers(testDispatcher))

        assertFailsWith<IllegalStateException> { store.read(NOTES) }
    }

    @Test
    fun `a saved note comes back as saved, replaced by a later save, per vault`() = runTest(testDispatcher) {
        store.save(NOTES, AREPAS)

        store.save(NOTES, AREPAS.copy(contentHash = "new"))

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

        assertEquals(listOf(leftOut), store.read(NOTES))
    }

    @Test
    fun `a deleted note is forgotten, and clearing forgets the vault's notes only`() = runTest(testDispatcher) {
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
