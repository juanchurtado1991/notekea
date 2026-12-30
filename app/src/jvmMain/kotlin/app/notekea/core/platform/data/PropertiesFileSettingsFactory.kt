package app.notekea.core.platform.data

import app.notekea.core.platform.domain.SettingsDamage
import app.notekea.core.platform.domain.SettingsHealth
import co.touchlab.kermit.Logger
import com.russhwolf.settings.PropertiesSettings
import com.russhwolf.settings.Settings
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.util.Properties
import kotlinx.coroutines.runBlocking
import okio.Buffer
import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/** The file has a copy, written after it: the copy takes the place of a file that is damaged or gone. */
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

    private fun load(): Properties {
        if (!fileSystem.exists(file)) {
            return readCopy()?.also { damage = SettingsDamage.MISSING_RESTORED } ?: Properties()
        }

        val onDisk = try {
            read(file)
        } catch (exception: IOException) {
            // Held by another program, not damaged: the copy serves, and a save only adds what changes to the file.
            logger.w(exception) { UNREADABLE_MESSAGE }
            return readCopy() ?: Properties()
        }

        if (onDisk != null) return onDisk

        val kept = readCopy()
        damage = if (kept == null) SettingsDamage.LOST else SettingsDamage.RESTORED
        return kept ?: Properties()
    }

    private fun readCopy(): Properties? = try {
        if (fileSystem.exists(copy)) read(copy) else null
    } catch (exception: IOException) {
        logger.w(exception) { UNREADABLE_MESSAGE }
        null
    }

    /** Null when the file is damaged; one that cannot be opened throws. */
    private fun read(from: Path): Properties? {
        val bytes = runBlocking { retrying { fileSystem.read(from) { readByteString() } } }
        val isDamaged = bytes.size == 0 || bytes.indexOf(NUL) >= 0
        if (isDamaged) return null

        return try {
            Properties().apply { load(Buffer().write(bytes).inputStream()) }
        } catch (exception: IllegalArgumentException) {
            logger.w(exception) { UNREADABLE_MESSAGE }
            null
        }
    }

    private fun save(properties: Properties) = synchronized(SAVING) {
        fileSystem.createDirectories(folder)

        val isThere = fileSystem.metadataOrNull(file)?.isRegularFile == true
        val onDisk = if (isThere) read(file) else null

        // Snapshot first: a key added by another thread mid-save would be taken as written without being.
        val saved = properties.clone() as Properties
        val changed = (saved.keys + written.keys).filter { saved[it] != written[it] }

        // A store puts all its keys for one that changed.
        val isKept = changed.isEmpty() && onDisk != null
        if (isKept) return@synchronized

        // Only this process's changes are merged over the disk, so another Notekea's settings survive; never write the
        // whole memory.
        val merged = onDisk ?: readCopy() ?: (written.clone() as Properties)

        changed.forEach { key ->
            val now = saved[key]
            if (now == null) merged.remove(key) else merged[key] = now
        }

        val isDamaged = isThere && onDisk == null
        write(merged) { if (isDamaged) fileSystem.setAside(file)?.let(::keepPrivate) }

        // Marked written only once on disk, so a failed save is retried.
        written.clear()
        written.putAll(saved)
    }

    private fun write(properties: Properties, beforeMove: () -> Unit) {
        val text = Buffer().apply { properties.store(outputStream(), null) }

        runBlocking {
            fileSystem.writeWhole(
                file,
                text.copy(),
                {
                    keepPrivate(it)
                    beforeMove()
                }
            )

            try {
                fileSystem.writeWhole(copy, text, ::keepPrivate)
            } catch (exception: IOException) {
                logger.w(exception) { NOT_COPIED_MESSAGE }
            }
        }
    }

    private fun keepPrivate(file: Path) {
        try {
            Files.setPosixFilePermissions(file.toNioPath(), PosixFilePermissions.fromString(OWNER_ONLY))
        } catch (_: UnsupportedOperationException) {
            // On Windows the folder itself is the person's own.
        } catch (exception: IOException) {
            // A drive that keeps no rights still keeps the settings.
            logger.w(exception) { NOT_PRIVATE_MESSAGE }
        }
    }

    companion object {
        private val SAVING = Any()
        private const val COPY_FILE_NAME = "settings.copy.properties"
        private const val LOG_TAG = "PropertiesFileSettings"
        private const val NOT_COPIED_MESSAGE = "The settings' copy could not be written"
        private const val NOT_PRIVATE_MESSAGE = "A settings file could not be made private"
        private const val OWNER_ONLY = "rw-------"
        private const val SETTINGS_FILE_NAME = "settings.properties"
        private const val UNREADABLE_MESSAGE = "A settings file is unreadable"

        // A whole file is never empty nor holds it: Properties writes the date first and escapes what is no letter.
        private val NUL = "\u0000".encodeUtf8()
    }
}
