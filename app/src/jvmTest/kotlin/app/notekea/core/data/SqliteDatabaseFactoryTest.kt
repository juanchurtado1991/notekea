package app.notekea.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.notekea.db.NotekeaDatabase
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager
import kotlin.io.path.deleteRecursively
import kotlin.io.path.exists
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class SqliteDatabaseFactoryTest {
    private val appData: Path = Files.createTempDirectory(TEMP_PREFIX).resolve(APP_DATA_FOLDER)

    @AfterTest
    fun deleteAppData() {
        appData.parent.deleteRecursively()
    }

    @Test
    fun `the database is created in the app data folder and keeps its rows`() {
        SqliteDatabaseFactory(appDataDirectory = appData.toString())
            .create()
            .noteCacheQueries
            .upsertNote(VAULT, NOTE, null, null, TITLE)

        val reopened = SqliteDatabaseFactory(appData.toString()).create()

        assertTrue(appData.resolve(SqliteDatabaseFactory.DATABASE_FILE_NAME).exists())

        assertEquals(
            listOf(TITLE),
            reopened
                .noteCacheQueries
                .selectNotes(vault = VAULT)
                .executeAsList()
                .map { it.title }
        )
    }

    @Test
    fun `a cache from before text tags is migrated and emptied, so every note is read again`() {
        createVersion1()

        val queries = SqliteDatabaseFactory(
            appData.toString()
        ).create().noteCacheQueries

        queries.insertTextTag(VAULT, NOTE, 0, TITLE)

        assertEquals(
            emptyList<String>() to listOf(TITLE),
            queries
                .selectNotes(vault = VAULT)
                .executeAsList()
                .map { it.path } to
                queries
                    .selectTextTags(vault = VAULT)
                    .executeAsList()
                    .map { it.tag }
        )
    }

    @Test
    fun `an older database gains the reason a note is left out of the index`() {
        createVersion1()

        val queries = SqliteDatabaseFactory(
            appData.toString()
        ).create().noteIndexStateQueries

        queries.upsertState(
            VAULT,
            NOTE,
            "",
            null,
            null,
            "v1",
            "TOO_LARGE"
        )

        assertEquals(
            listOf("TOO_LARGE"),
            queries
                .selectStates(vault = VAULT)
                .executeAsList()
                .map { it.skip_reason }
        )
    }

    @Test
    fun `documents indexed without their tables' rows are read again, and the others are not`() {
        createVersion1()
        val url = URL_PREFIX + appData.resolve(SqliteDatabaseFactory.DATABASE_FILE_NAME)

        JdbcSqliteDriver(url).use { driver ->
            NotekeaDatabase.Schema.migrate(driver, 1, BEFORE_TABLES)
            val queries = NotekeaDatabase(driver).noteIndexStateQueries
            listOf(NOTE, "Costs.ODT", "Guide.pdf").forEach { queries.upsertState(VAULT, it, "hash", 1, 1, "v1", null) }
            driver.execute(null, "PRAGMA user_version = $BEFORE_TABLES", 0)
        }

        val states = SqliteDatabaseFactory(appData.toString())
            .create()
            .noteIndexStateQueries
            .selectStates(vault = VAULT)
            .executeAsList()

        assertEquals(
            mapOf(NOTE to 1L, "Costs.ODT" to null, "Guide.pdf" to 1L),
            states.associate { it.path to it.modified_at }
        )
    }

    @Test
    fun `notes cached when a comment was read as a value are read again`() {
        assertReadAgain(cachedAt = BEFORE_COMMENTS)
    }

    @Test
    fun `notes cached when a Hindi tag was cut at its first vowel are read again`() {
        assertReadAgain(cachedAt = BEFORE_MARKS)
    }

    @Test
    fun `a file that is not a database is replaced by an empty one`() {
        Files.createDirectories(appData)
        appData.resolve(SqliteDatabaseFactory.DATABASE_FILE_NAME).writeText(GARBAGE)

        val database = SqliteDatabaseFactory(appData.toString()).create()

        assertEquals(
            emptyList(),
            database.noteCacheQueries.selectNotes(VAULT).executeAsList()
        )
    }

    private fun assertReadAgain(cachedAt: Long) {
        createVersion1()
        val url = URL_PREFIX + appData.resolve(SqliteDatabaseFactory.DATABASE_FILE_NAME)

        JdbcSqliteDriver(url).use { driver ->
            NotekeaDatabase.Schema.migrate(driver, 1, cachedAt)
            NotekeaDatabase(driver).noteCacheQueries.upsertNote(VAULT, NOTE, 1, 1, null)
            driver.execute(null, "PRAGMA user_version = $cachedAt", 0)
        }

        val cached = SqliteDatabaseFactory(appData.toString())
            .create()
            .noteCacheQueries
            .selectNotes(vault = VAULT)
            .executeAsList()

        assertEquals(emptyList(), cached)
    }

    /** The database as the app's first version made it, with one note. */
    private fun createVersion1() {
        Files.createDirectories(appData)

        DriverManager
            .getConnection(
                URL_PREFIX + appData.resolve(SqliteDatabaseFactory.DATABASE_FILE_NAME)
            ).use {
                it.createStatement().use { statement ->
                    VERSION_1_SCHEMA.forEach { sql -> statement.executeUpdate(sql) }
                }
            }
    }

    companion object {
        private const val BEFORE_COMMENTS = 9L
        private const val BEFORE_MARKS = 10L
        private const val BEFORE_TABLES = 8L
        private const val URL_PREFIX = "jdbc:sqlite:"
        private val VERSION_1_SCHEMA = listOf(
            "CREATE TABLE note_cache (vault TEXT NOT NULL, path TEXT NOT NULL, size INTEGER, modified_at INTEGER, " +
                "title TEXT, PRIMARY KEY (vault, path))",
            "CREATE TABLE note_cache_tag (vault TEXT NOT NULL, path TEXT NOT NULL, position INTEGER NOT NULL, " +
                "tag TEXT NOT NULL, PRIMARY KEY (vault, path, position))",
            "CREATE INDEX note_cache_tag_by_tag ON note_cache_tag (vault, tag)",
            "CREATE TABLE note_cache_alias (vault TEXT NOT NULL, path TEXT NOT NULL, position INTEGER NOT NULL, " +
                "alias TEXT NOT NULL, PRIMARY KEY (vault, path, position))",
            "INSERT INTO note_cache (vault, path, title) VALUES ('/home/ana/Notes', 'Welcome.md', 'Old')",
            "PRAGMA user_version = 1"
        )
        private const val APP_DATA_FOLDER = "notekea"
        private const val GARBAGE = "this is not a SQLite database, it is a note someone saved here by mistake"
        private const val NOTE = "Welcome.md"
        private const val TEMP_PREFIX = "notekea-database"
        private const val TITLE = "Welcome"
        private const val VAULT = "/home/ana/Notes"
    }
}
