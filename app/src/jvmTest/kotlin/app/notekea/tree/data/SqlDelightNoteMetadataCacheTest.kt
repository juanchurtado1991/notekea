package app.notekea.tree.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.notekea.core.data.BuggyDriver
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.db.NotekeaDatabase
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class SqlDelightNoteMetadataCacheTest {
    private val testDispatcher = StandardTestDispatcher()
    private val driver = JdbcSqliteDriver(url = JdbcSqliteDriver.IN_MEMORY).also {
        NotekeaDatabase.Schema.create(it)
    }
    private val cache = SqlDelightNoteMetadataCache(
        NotekeaDatabase(driver),
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `notes come back with their metadata in order, per vault`() = runTest(
        testDispatcher
    ) {
        cache.update(
            NOTES,
            listOf(AREPAS, LISBON),
            emptyList()
        )

        cache.update(WORK, listOf(LISBON), emptyList())

        assertEquals(
            listOf(AREPAS, LISBON),
            cache.read(vaultPath = NOTES).sortedBy { it.file.path.value }
        )

        assertEquals(
            listOf(LISBON),
            cache.read(WORK)
        )
    }

    @Test
    fun `a vault cached before tasks is read again from its notes`() = runTest(
        testDispatcher
    ) {
        val old = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        NotekeaDatabase.Schema.create(old)
        old.execute(null, "DROP TABLE note_cache_task", 0)
        old.execute(null, "INSERT INTO note_cache (vault, path) VALUES ('$NOTES', 'Old.md')", 0)

        NotekeaDatabase.Schema.migrate(
            old,
            5,
            NotekeaDatabase.Schema.version
        )

        val cached = SqlDelightNoteMetadataCache(
            database = NotekeaDatabase(old),
            dispatchers = FakeAppDispatchers(testDispatcher)
        ).read(NOTES)

        assertEquals(emptyList(), cached)
    }

    @Test
    fun `a vault cached with the task places and tags read before is read again from its notes`() = runTest(
        testDispatcher
    ) {
        cache.update(NOTES, listOf(AREPAS, LISBON), emptyList())

        NotekeaDatabase.Schema.migrate(driver, 6, NotekeaDatabase.Schema.version)
        val cached = cache.read(NOTES)

        assertEquals(emptyList(), cached)
    }

    @Test
    fun `a vault cached with comments in its lists' items is read again from its notes`() = runTest(testDispatcher) {
        cache.update(NOTES, listOf(AREPAS, LISBON), emptyList())

        NotekeaDatabase.Schema.migrate(driver, 7, NotekeaDatabase.Schema.version)

        assertEquals(emptyList(), cache.read(NOTES))
    }

    @Test
    fun `a note's tasks come back as they were, and go with it`() = runTest(
        testDispatcher
    ) {
        val task = NoteTask(
            3,
            20,
            "Book the flights",
            false,
            "Bookings",
            CalendarDate(2026, 11, 20)
        )

        val planned = AREPAS.copy(
            metadata = AREPAS.metadata.copy(tasks = listOf(task, task.copy(25)))
        )

        cache.update(NOTES, listOf(planned), emptyList())

        val kept = cache
            .read(NOTES)
            .single()
            .metadata.tasks

        cache.update(NOTES, emptyList(), listOf(planned.file.path))

        cache.update(NOTES, listOf(AREPAS), emptyList())

        assertEquals(planned.metadata.tasks, kept)

        assertEquals(
            emptyList(),
            cache
                .read(NOTES)
                .single()
                .metadata.tasks
        )
    }

    @Test
    fun `a changed note replaces its tags and a removed one is forgotten`() = runTest(
        testDispatcher
    ) {
        cache.update(
            NOTES,
            listOf(AREPAS, LISBON),
            emptyList()
        )

        val retagged = AREPAS.copy(
            metadata = AREPAS.metadata.copy(
                listOf("dinner"),
                emptyList(),
                textTags = listOf("lunch")
            )
        )

        cache.update(
            NOTES,
            listOf(retagged),
            listOf(LISBON.file.path)
        )

        assertEquals(
            listOf(retagged),
            cache.read(NOTES)
        )
    }

    @Test
    fun `a bug is not taken for a broken database`() = runTest(testDispatcher) {
        val cache = SqlDelightNoteMetadataCache(
            NotekeaDatabase(BuggyDriver(driver)),
            FakeAppDispatchers(testDispatcher)
        )

        assertFailsWith<IllegalStateException> { cache.read(NOTES) }
    }

    @Test
    fun `a broken database reads as empty and skips updates instead of failing`() = runTest(
        testDispatcher
    ) {
        cache.update(NOTES, listOf(AREPAS), emptyList())

        driver.execute(null, "DROP TABLE note_cache", 0)

        cache.update(NOTES, listOf(LISBON), emptyList())

        assertEquals(
            emptyList(),
            cache.read(NOTES)
        )
    }

    companion object {
        private const val NOTES = "/home/ana/Notes"
        private const val WORK = "/home/ana/Work"
        private val AREPAS = NoteEntry(
            NoteFile(
                RelativePath("Recipes/Arepas.md"),
                120L,
                Instant.fromEpochMilliseconds(1_800_000_000_000L)
            ),
            NoteMetadata(
                listOf("recipe", "venezuelan"),
                listOf("Arepa", "Corn bread"),
                "Arepas",
                listOf("weekend", "recipe/drinks"),
                listOf(
                    NoteProperty(
                        "author",
                        PropertyValue.Text("Ana")
                    ),
                    NoteProperty(
                        "rating",
                        PropertyValue.Number("4.5")
                    ),
                    NoteProperty(
                        "finished",
                        PropertyValue.Checkbox(true)
                    ),
                    NoteProperty(
                        "read",
                        PropertyValue.Date(CalendarDate(2026, 3, 2))
                    ),
                    NoteProperty(
                        "tags",
                        PropertyValue.Items(listOf("recipe", "venezuelan"))
                    ),
                    NoteProperty(
                        "none",
                        PropertyValue.Items(emptyList())
                    ),
                    NoteProperty(
                        "nested",
                        PropertyValue.Other("nested:\n  a: 1")
                    )
                )
            )
        )
        private val LISBON = NoteEntry(
            NoteFile(
                RelativePath("Travel/Lisbon trip.md"),
                null,
                null
            ),
            NoteMetadata.NONE
        )
    }
}
