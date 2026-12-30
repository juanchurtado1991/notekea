package app.notekea.core.platform.data

import co.touchlab.kermit.Logger
import com.russhwolf.settings.PropertiesSettings
import com.russhwolf.settings.Settings
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Properties

class PropertiesFileSettingsFactory(private val appDataDirectory: String) {
    private val logger = Logger.withTag(LOG_TAG)

    private val written = Properties()

    fun create(): Settings {
        val file = Path.of(appDataDirectory, SETTINGS_FILE_NAME)

        val loaded = load(file)
        written.putAll(loaded)

        return PropertiesSettings(loaded, { save(it, file) })
    }

    private fun load(file: Path): Properties = read(file) ?: Properties()

    private fun read(file: Path): Properties? {
        val properties = Properties()
        if (!Files.exists(file)) return properties

        try {
            Files.newInputStream(file).use { properties.load(it) }
        } catch (exception: IOException) {
            logger.w(exception) { UNREADABLE_MESSAGE }
            return null
        } catch (exception: IllegalArgumentException) {
            logger.w(exception) { UNREADABLE_MESSAGE }
            return null
        }

        return properties
    }

    private fun moveIntoPlace(source: Path, target: Path) {
        try {
            Files.move(
                source,
                target,
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun save(properties: Properties, file: Path) = synchronized(SAVING) {
        Files.createDirectories(file.parent)
        val temporaryFile = Files.createTempFile(file.parent, SETTINGS_FILE_NAME, TEMPORARY_SUFFIX)

        // Only this process's changes are merged over the disk, so another Notekea's settings survive; never write the
        // whole memory.
        val merged = read(file) ?: (written.clone() as Properties)

        // Snapshot first: a key added by another thread mid-save would be taken as written without being.
        val saved = properties.clone() as Properties

        (saved.stringPropertyNames() + written.stringPropertyNames()).forEach { key ->
            val now = saved.getProperty(key)
            val isChanged = now != written.getProperty(key)

            when {
                !isChanged -> Unit
                now == null -> merged.remove(key)
                else -> merged.setProperty(key, now)
            }
        }

        try {
            Files.newOutputStream(temporaryFile).use { merged.store(it, null) }
            moveIntoPlace(temporaryFile, file)

            // Marked written only once on disk, so a failed save is retried.
            written.clear()
            written.putAll(saved)
        } finally {
            Files.deleteIfExists(temporaryFile)
        }
    }

    companion object {
        private val SAVING = Any()
        private const val LOG_TAG = "PropertiesFileSettings"
        private const val SETTINGS_FILE_NAME = "settings.properties"
        private const val TEMPORARY_SUFFIX = ".tmp"
        private const val UNREADABLE_MESSAGE = "Settings file is unreadable; starting with empty settings"
    }
}
