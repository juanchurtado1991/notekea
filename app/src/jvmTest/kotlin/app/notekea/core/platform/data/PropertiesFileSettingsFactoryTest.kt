package app.notekea.core.platform.data

import app.notekea.core.notes.data.RecordingFileHandle
import app.notekea.core.notes.data.refusingMoves
import app.notekea.core.platform.domain.SettingsDamage
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Source
import org.junit.Assume.assumeTrue

@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class PropertiesFileSettingsFactoryTest {
    private val root: java.nio.file.Path = createTempDirectory(TEMP_PREFIX)
    private val appData: java.nio.file.Path = root.resolve(APP_DATA_FOLDER)

    @AfterTest
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun `settings are saved in the app data directory and survive a restart`() {
        PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create().putString(KEY, VALUE)

        val reloaded = PropertiesFileSettingsFactory(appData.toString()).create()

        assertTrue(appData.resolve(SETTINGS_FILE).exists())

        assertEquals(VALUE, reloaded.getStringOrNull(KEY))

        assertEquals(
            listOf(COPY_FILE, SETTINGS_FILE),
            filesThere()
        )
    }

    @Test
    fun `two apps running each keep what the other saved, and a key one removes stays removed`() {
        val first = PropertiesFileSettingsFactory(appData.toString()).create()

        first.putString("theme", "forest")

        first.putString("old", "x")

        val second = PropertiesFileSettingsFactory(appData.toString()).create()

        second.putString("language", "es")

        first.putString("theme", "ocean")

        first.remove("old")

        second.putString("size", "large")

        val now = PropertiesFileSettingsFactory(appData.toString()).create()

        assertEquals(
            listOf("ocean", "es", "large", null),
            listOf("theme", "language", "size", "old").map {
                now.getStringOrNull(it)
            }
        )
    }

    @Test
    fun `an unreadable settings file starts empty instead of failing`() {
        Files.createDirectories(appData)
        appData.resolve(SETTINGS_FILE).writeText(MALFORMED)
        val settings = PropertiesFileSettingsFactory(appData.toString()).create()
        assertEquals(emptySet(), settings.keys)
    }

    @Test
    fun `settings changed from several threads at once are all saved, none failing`() {
        val settings = PropertiesFileSettingsFactory(appData.toString()).create()
        val pool = Executors.newFixedThreadPool(THREADS)
        val failures = ConcurrentLinkedQueue<Throwable>()

        val writes = (0 until THREADS).map { thread ->
            pool.submit {
                repeat(WRITES) { write ->
                    try {
                        settings.putString("key.$thread.$write", VALUE)
                    } catch (exception: Exception) {
                        failures += exception
                    }
                }
            }
        }

        writes.forEach { it.get() }

        pool.shutdown()

        val reloaded = PropertiesFileSettingsFactory(appData.toString()).create()

        assertEquals(emptyList<Throwable>() to THREADS * WRITES, failures.toList() to reloaded.keys.size)
    }

    @Test
    fun `two apps saving in one folder at once never fail, and leave no temporary file`() {
        val apps = List(2) {
            PropertiesFileSettingsFactory(appData.toString()).create()
        }

        val pool = Executors.newFixedThreadPool(THREADS)
        val failures = ConcurrentLinkedQueue<Throwable>()

        val writes = (0 until THREADS).map { thread ->
            pool.submit {
                repeat(WRITES) { write ->
                    try {
                        apps[thread % apps.size].putString("key.$thread.$write", VALUE)
                    } catch (exception: Exception) {
                        failures += exception
                    }
                }
            }
        }

        writes.forEach { it.get() }

        pool.shutdown()

        assertEquals(
            emptyList<Throwable>() to listOf(COPY_FILE, SETTINGS_FILE),
            failures.toList() to filesThere()
        )
    }

    @Test
    fun `a change whose save failed is written by the next save that works`() {
        val settings = PropertiesFileSettingsFactory(appData.toString()).create()
        val file = appData.resolve(SETTINGS_FILE)

        Files.createDirectories(file.resolve("in the way"))

        val failure = runCatching { settings.putString("theme", "forest") }

        file.deleteRecursively()

        settings.putString("language", "es")

        val reloaded = PropertiesFileSettingsFactory(appData.toString()).create()

        assertEquals(
            listOf<Any?>(true, "forest", "es"),
            listOf<Any?>(
                failure.isFailure,
                reloaded.getStringOrNull("theme"),
                reloaded.getStringOrNull("language")
            )
        )
    }

    @Test
    fun `a save that cannot read the file keeps the settings this app knows`() {
        val settings = PropertiesFileSettingsFactory(appData.toString()).create()

        settings.putString("theme", "forest")
        settings.putString("language", "es")
        appData.resolve(SETTINGS_FILE).writeText(MALFORMED)
        settings.putString("size", "large")

        val reloaded = PropertiesFileSettingsFactory(appData.toString()).create()

        assertEquals(
            listOf("forest", "es", "large"),
            listOf("theme", "language", "size").map { reloaded.getStringOrNull(it) }
        )
    }

    @Test
    fun `a damaged file gives back the settings of the last save, and is kept beside the new one`() {
        val damages = mapOf("cut" to MALFORMED, "emptied" to "", "blanked by a power cut" to "\u0000".repeat(4_096))

        damages.forEach { (name, damaged) ->
            PropertiesFileSettingsFactory(appData.toString()).create().putString("vaults.recent", "/home/ana/$name")
            appData.resolve(SETTINGS_FILE).writeText(damaged)

            val factory = PropertiesFileSettingsFactory(appData.toString())
            val settings = factory.create()
            settings.putString("theme", "forest")

            val after = PropertiesFileSettingsFactory(appData.toString())
            val reloaded = after.create()

            assertEquals(
                listOf<Any?>("/home/ana/$name", SettingsDamage.RESTORED, "forest", null),
                listOf(
                    settings.getStringOrNull("vaults.recent"),
                    factory.damage,
                    reloaded.getStringOrNull("theme"),
                    after.damage
                ),
                name
            )
        }

        val aside = filesThere().filter { "unread" in it }.map { appData.resolve(it).readText() }
        assertEquals(damages.values.toSet(), aside.toSet())
    }

    @Test
    fun `a damaged file with no good copy starts empty, says so, and is not written over`() {
        Files.createDirectories(appData)
        appData.resolve(SETTINGS_FILE).writeText(MALFORMED)

        val factory = PropertiesFileSettingsFactory(appData.toString())
        factory.create().putString("theme", "forest")

        assertEquals(
            SettingsDamage.LOST to MALFORMED,
            factory.damage to appData.resolve("settings.unread-1.properties").readText()
        )
    }

    @Test
    fun `a settings file that is gone is put back from its copy, and with neither the app starts anew`() {
        PropertiesFileSettingsFactory(appData.toString()).create().putString("theme", "forest")
        Files.delete(appData.resolve(SETTINGS_FILE))

        val factory = PropertiesFileSettingsFactory(appData.toString())
        val settings = factory.create()
        settings.putString("language", "es")
        val after = PropertiesFileSettingsFactory(appData.toString())
        val keys = after.create().keys

        appData.deleteRecursively()
        val anew = PropertiesFileSettingsFactory(appData.toString())

        assertEquals(
            listOf<Any?>("forest", SettingsDamage.MISSING_RESTORED, setOf("theme", "language"), null, 0, null),
            listOf(
                settings.getStringOrNull("theme"),
                factory.damage,
                keys,
                after.damage,
                anew.create().size,
                anew.damage
            )
        )
    }

    @Test
    fun `setting a damaged file aside never leaves the place empty, stopped at any point`() {
        PropertiesFileSettingsFactory(appData.toString()).create().putString("theme", "forest")
        appData.resolve(SETTINGS_FILE).writeText(MALFORMED)
        val isThere = mutableListOf<Boolean>()

        val watched = object : ForwardingFileSystem(FileSystem.SYSTEM) {
            override fun atomicMove(source: Path, target: Path) {
                isThere += appData.resolve(SETTINGS_FILE).exists()
                super.atomicMove(source, target)
                isThere += appData.resolve(SETTINGS_FILE).exists()
            }
        }

        PropertiesFileSettingsFactory(appData.toString(), watched).create().putString("language", "es")

        assertEquals(setOf(true), isThere.toSet())
    }

    @Test
    fun `a damaged file whose place cannot be taken is set aside once, however often it is tried`() {
        Files.createDirectories(appData)
        appData.resolve(SETTINGS_FILE).writeText(MALFORMED)
        val settings = PropertiesFileSettingsFactory(appData.toString(), FileSystem.SYSTEM.refusingMoves()).create()

        repeat(2) { runCatching { settings.putString("theme", "forest") } }

        assertEquals(listOf(SETTINGS_FILE, "settings.unread-1.properties"), filesThere())
    }

    @Test
    fun `a file another program holds is not told as damaged, nor written over`() {
        PropertiesFileSettingsFactory(appData.toString()).create().putString("theme", "forest")
        var isHeld = true

        val held = object : ForwardingFileSystem(FileSystem.SYSTEM) {
            override fun source(file: Path): Source =
                if (isHeld && file.name == SETTINGS_FILE) throw IOException("File in use") else super.source(file)
        }

        val factory = PropertiesFileSettingsFactory(appData.toString(), held)
        val settings = factory.create()
        val refused = runCatching { settings.putString("language", "es") }.isFailure
        isHeld = false
        settings.putString("size", "large")

        assertEquals(
            listOf<Any?>("forest", null, true, setOf("theme", "language", "size"), listOf(COPY_FILE, SETTINGS_FILE)),
            listOf(
                settings.getStringOrNull("theme"),
                factory.damage,
                refused,
                PropertiesFileSettingsFactory(appData.toString()).create().keys,
                filesThere()
            )
        )
    }

    @Test
    fun `a key put as it was writes nothing`() {
        var moves = 0

        val watched = object : ForwardingFileSystem(FileSystem.SYSTEM) {
            override fun atomicMove(source: Path, target: Path) {
                moves++
                super.atomicMove(source, target)
            }
        }

        val settings = PropertiesFileSettingsFactory(appData.toString(), watched).create()
        repeat(3) { settings.putString(KEY, VALUE) }

        assertEquals(2, moves)
    }

    @Test
    fun `the settings and their copies are for their owner only`() {
        assumeTrue("posix" in FileSystems.getDefault().supportedFileAttributeViews())
        PropertiesFileSettingsFactory(appData.toString()).create().putString("theme", "forest")
        appData.resolve(SETTINGS_FILE).writeText(MALFORMED)
        PropertiesFileSettingsFactory(appData.toString()).create().putString("theme", "ocean")

        val rights =
            filesThere().map { PosixFilePermissions.toString(Files.getPosixFilePermissions(appData.resolve(it))) }

        assertEquals(List(3) { "rw-------" }, rights)
    }

    @Test
    fun `settings reach the disk before they take the file's place, which another program may hold a moment`() {
        val events = mutableListOf<String>()

        val watched = object : ForwardingFileSystem(FileSystem.SYSTEM) {
            override fun openReadWrite(file: Path, mustCreate: Boolean, mustExist: Boolean) =
                RecordingFileHandle(super.openReadWrite(file, mustCreate, mustExist)) { events += "flushed" }

            override fun atomicMove(source: Path, target: Path) {
                events += "moved"
                super.atomicMove(source, target)
            }
        }

        PropertiesFileSettingsFactory(appData.toString(), watched.refusingMoves(2)).create().putString(KEY, VALUE)

        val reloaded = PropertiesFileSettingsFactory(appData.toString()).create()
        assertEquals(
            listOf("flushed", "moved", "flushed", "moved") to VALUE,
            events.toList() to reloaded.getStringOrNull(KEY)
        )
    }

    private fun filesThere(): List<String> = Files.list(appData).use { files ->
        files.map { it.fileName.toString() }.sorted().toList()
    }

    companion object {
        private const val THREADS = 8
        private const val WRITES = 50
        private const val APP_DATA_FOLDER = "notekea"
        private const val KEY = "vaults.recent.count"
        private const val MALFORMED = "broken=\\u12"
        private const val COPY_FILE = "settings.copy.properties"
        private const val SETTINGS_FILE = "settings.properties"
        private const val TEMP_PREFIX = "notekea-settings"
        private const val VALUE = "1"
    }
}
