package app.notekea.core.platform.data

import app.notekea.core.platform.domain.SettingsDamage
import app.notekea.core.platform.domain.SettingsHealth
import co.touchlab.kermit.Logger
import com.russhwolf.settings.PropertiesSettings
import com.russhwolf.settings.Settings
import java.util.Properties
import kotlinx.coroutines.runBlocking
import okio.Buffer
import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/** The file has a copy, written after it: a damaged file is set aside and the copy takes its place. */
class PropertiesFileSettingsFactory(appDataDirectory: String, private val fileSystem: FileSystem = FileSystem.SYSTEM) :
    SettingsHealth {
    private val logger = Logger.withTag(LOG_TAG)
    private val folder = appDataDirectory.toPath()
    private val file = folder / SETTINGS_FILE_NAME
    private val copy = folder / COPY_FILE_NAME

    private val written = Properties()

    override var damage: SettingsDamage? = null
        private set

    fun create(): Settings {
        val loaded = load()
        written.putAll(loaded)

        return PropertiesSettings(loaded, ::save)
    }

    // With no file there is nothing to put back: whoever took it away starts anew.
    private fun load(): Properties {
        val isThere = fileSystem.exists(file)
        if (!isThere) return Properties()
        read(file)?.let { return it }

        val kept = read(copy)
        damage = if (kept == null) SettingsDamage.LOST else SettingsDamage.RESTORED
        return kept ?: Properties()
    }

    private fun read(from: Path): Properties? = try {
        val bytes = fileSystem.read(from) { readByteString() }
        val isDamaged = bytes.size == 0 || bytes.indexOf(NUL) >= 0
        if (isDamaged) null else Properties().apply { load(Buffer().write(bytes).inputStream()) }
    } catch (exception: IOException) {
        unreadable(exception)
    } catch (exception: IllegalArgumentException) {
        unreadable(exception)
    }

    private fun unreadable(exception: Exception): Properties? {
        logger.w(exception) { UNREADABLE_MESSAGE }
        return null
    }

    private fun save(properties: Properties) = synchronized(SAVING) {
        fileSystem.createDirectories(folder)

        // Only this process's changes are merged over the disk, so another Notekea's settings survive; never write the
        // whole memory.
        val isThere = fileSystem.metadataOrNull(file)?.isRegularFile == true
        val onDisk = if (isThere) read(file) else null
        val merged = onDisk ?: read(copy).takeIf { isThere } ?: (written.clone() as Properties)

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

        val isDamaged = isThere && onDisk == null
        write(merged) { if (isDamaged) fileSystem.setAside(file) }

        // Marked written only once on disk, so a failed save is retried.
        written.clear()
        written.putAll(saved)
    }

    private fun write(properties: Properties, beforeMove: () -> Unit) {
        val text = Buffer().apply { properties.store(outputStream(), null) }

        runBlocking {
            fileSystem.writeWhole(file, text.copy(), { beforeMove() })

            try {
                fileSystem.writeWhole(copy, text)
            } catch (exception: IOException) {
                logger.w(exception) { NOT_COPIED_MESSAGE }
            }
        }
    }

    companion object {
        private val SAVING = Any()
        private const val COPY_FILE_NAME = "settings.copy.properties"
        private const val LOG_TAG = "PropertiesFileSettings"
        private const val NOT_COPIED_MESSAGE = "The settings' copy could not be written"
        private const val SETTINGS_FILE_NAME = "settings.properties"
        private const val UNREADABLE_MESSAGE = "A settings file is unreadable"

        // A whole file is never empty nor holds it: Properties writes the date first and escapes what is no letter.
        private val NUL = "\u0000".encodeUtf8()
    }
}
