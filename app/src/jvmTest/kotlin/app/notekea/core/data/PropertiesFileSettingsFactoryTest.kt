package app.notekea.core.data

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.exists
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class PropertiesFileSettingsFactoryTest {
    private val root: Path = createTempDirectory(prefix = TEMP_PREFIX)
    private val appData: Path = root.resolve(APP_DATA_FOLDER)

    @AfterTest
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun `settings are saved in the app data directory and survive a restart`() {
        PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create().putString(
            key = KEY,
            value = VALUE
        )

        val reloaded = PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create()

        assertTrue(actual = appData.resolve(SETTINGS_FILE).exists())

        assertEquals(
            expected = VALUE,
            actual = reloaded.getStringOrNull(key = KEY)
        )

        assertEquals(
            expected = listOf(SETTINGS_FILE),
            actual = Files.list(appData).use { files ->
                files.map { it.fileName.toString() }.toList()
            }
        )
    }

    // The code review of 2026-11-13: each Notekea wrote its whole memory, undoing what the other had saved.
    @Test
    fun `two apps running each keep what the other saved, and a key one removes stays removed`() {
        val first = PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create()

        first.putString(key = "theme", value = "forest")

        first.putString(key = "old", value = "x")

        val second = PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create()

        second.putString(key = "language", value = "es")

        first.putString(key = "theme", value = "ocean")

        first.remove(key = "old")

        second.putString(key = "size", value = "large")

        val now = PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create()

        assertEquals(
            expected = listOf("ocean", "es", "large", null),
            actual = listOf("theme", "language", "size", "old").map {
                now.getStringOrNull(key = it)
            }
        )
    }

    @Test
    fun `an unreadable settings file starts empty instead of failing`() {
        Files.createDirectories(appData)
        appData.resolve(SETTINGS_FILE).writeText(text = MALFORMED)
        val settings = PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create()
        assertEquals(expected = emptySet(), actual = settings.keys)
    }

    @Test
    fun `settings changed from several threads at once are all saved, none failing`() {
        // Opening a folder saves the tree's open folders and the tabs at the same time: one save must not move the
        // temporary file away while the other is still writing it.
        val settings = PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create()
        val pool = Executors.newFixedThreadPool(THREADS)
        val failures = ConcurrentLinkedQueue<Throwable>()

        val writes = (0 until THREADS).map { thread ->
            pool.submit {
                repeat(times = WRITES) { write ->
                    try {
                        settings.putString(key = "key.$thread.$write", value = VALUE)
                    } catch (exception: Exception) {
                        failures += exception
                    }
                }
            }
        }

        writes.forEach { it.get() }

        pool.shutdown()

        val reloaded = PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create()

        assertEquals(
            expected = emptyList<Throwable>() to THREADS * WRITES,
            actual = failures.toList() to reloaded.keys.size
        )
    }

    @Test
    fun `two apps saving in one folder at once never fail, and leave no temporary file`() {
        // 1.3-03 on CI: the Auto-Test's quitting Notekea and the next one saved at once, each with its own lock, and
        // one moved the shared temporary file away from the other (NoSuchFileException: settings.properties.tmp).
        val apps = List(size = 2) {
            PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create()
        }

        val pool = Executors.newFixedThreadPool(THREADS)
        val failures = ConcurrentLinkedQueue<Throwable>()

        val writes = (0 until THREADS).map { thread ->
            pool.submit {
                repeat(times = WRITES) { write ->
                    try {
                        apps[thread % apps.size].putString(
                            key = "key.$thread.$write",
                            value = VALUE
                        )
                    } catch (exception: Exception) {
                        failures += exception
                    }
                }
            }
        }

        writes.forEach { it.get() }

        pool.shutdown()

        assertEquals(
            expected = emptyList<Throwable>() to listOf(SETTINGS_FILE),
            actual =
            failures.toList() to Files.list(appData).use { files ->
                files.map { it.fileName.toString() }.toList()
            }
        )
    }

    // The code review of 2026-11-22: a change was taken as written before it was on disk, so one whose save failed
    // was left out of every later save.
    @Test
    fun `a change whose save failed is written by the next save that works`() {
        val settings = PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create()
        val file = appData.resolve(SETTINGS_FILE)

        Files.createDirectories(file.resolve("in the way"))

        val failure = runCatching { settings.putString(key = "theme", value = "forest") }

        file.deleteRecursively()

        settings.putString(key = "language", value = "es")

        val reloaded = PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create()

        assertEquals(
            expected = listOf<Any?>(true, "forest", "es"),
            actual = listOf<Any?>(
                failure.isFailure,
                reloaded.getStringOrNull(key = "theme"),
                reloaded.getStringOrNull(key = "language")
            )
        )
    }

    // The code review of 2026-12-11: a save that could not read the file merged onto nothing and wrote only its own
    // change, wiping every other setting.
    @Test
    fun `a save that cannot read the file keeps the settings this app knows`() {
        val settings = PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create()

        settings.putString(key = "theme", value = "forest")
        settings.putString(key = "language", value = "es")
        appData.resolve(SETTINGS_FILE).writeText(text = MALFORMED)
        settings.putString(key = "size", value = "large")

        val reloaded = PropertiesFileSettingsFactory(appDataDirectory = appData.toString()).create()

        assertEquals(
            expected = listOf("forest", "es", "large"),
            actual = listOf("theme", "language", "size").map { reloaded.getStringOrNull(key = it) }
        )
    }

    companion object {
        private const val THREADS = 8
        private const val WRITES = 50
        private const val APP_DATA_FOLDER = "notekea"
        private const val KEY = "vaults.recent.count"
        private const val MALFORMED = "broken=\\u12"
        private const val SETTINGS_FILE = "settings.properties"
        private const val TEMP_PREFIX = "notekea-settings"
        private const val VALUE = "1"
    }
}
