package app.notekea.core.platform.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.notekea.db.NotekeaDatabase
import co.touchlab.kermit.Logger
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.sql.SQLException

/** Holds only what can be rebuilt from the vaults: a corrupt file is deleted. */
class SqliteDatabaseFactory(private val appDataDirectory: String) {
    private val logger = Logger.withTag(LOG_TAG)

    fun create(): NotekeaDatabase = NotekeaDatabase(openDriver())

    private fun open(url: String): SqlDriver = JdbcSqliteDriver(url, schema = NotekeaDatabase.Schema)

    private fun openDriver(): SqlDriver {
        val file = Path.of(appDataDirectory, DATABASE_FILE_NAME)

        return try {
            Files.createDirectories(file.parent)
            openOrRecreate(file)
        } catch (exception: IOException) {
            logger.w(exception) { IN_MEMORY_MESSAGE }
            open(JdbcSqliteDriver.IN_MEMORY)
        } catch (exception: SQLException) {
            logger.w(exception) { IN_MEMORY_MESSAGE }
            open(JdbcSqliteDriver.IN_MEMORY)
        }
    }

    private fun openOrRecreate(file: Path): SqlDriver = try {
        open(URL_PREFIX + file)
    } catch (exception: SQLException) {
        // Only a corrupt file is recreated: a locked file or full disk must not cost the cache.
        val isBroken = BROKEN.any {
            exception.message.orEmpty().contains(it, true)
        }

        if (!isBroken) throw exception
        logger.w(exception) { RECREATE_MESSAGE }
        Files.deleteIfExists(file)
        open(URL_PREFIX + file)
    }

    companion object {
        const val DATABASE_FILE_NAME = "notekea.db"
        private val BROKEN = listOf("SQLITE_CORRUPT", "SQLITE_NOTADB", "malformed", "not a database")
        private const val IN_MEMORY_MESSAGE = "Database unavailable; running without a cache"
        private const val LOG_TAG = "SqliteDatabaseFactory"
        private const val RECREATE_MESSAGE = "Database unreadable; creating it again"
        private const val URL_PREFIX = "jdbc:sqlite:"
    }
}
