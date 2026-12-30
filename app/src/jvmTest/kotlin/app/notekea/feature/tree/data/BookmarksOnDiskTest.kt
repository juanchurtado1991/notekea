package app.notekea.feature.tree.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.platform.data.PropertiesFileSettingsFactory
import app.notekea.feature.tree.domain.bookmarks.Bookmarks
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.listDirectoryEntries
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class BookmarksOnDiskTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val appData = createTempDirectory(TEMP_PREFIX)

    @AfterTest
    fun tearDown() {
        appData.deleteRecursively()
    }

    @Test
    fun `the bookmarks of one run are back in the next, in their order`() = runTest(testDispatcher) {
        val bookmarks = Bookmarks(
            listOf(
                "Recipes/Café con leche.md",
                "Projects",
                "attachments/Arepas plate.png",
                "Notes with spaces.md"
            ).map { RelativePath(it) }
        )

        store().update(VAULT) { bookmarks }

        assertEquals(
            bookmarks to setOf("settings.copy.properties", "settings.properties"),
            store().read(vaultPath = VAULT) to
                appData.listDirectoryEntries().map { it.fileName.toString() }.toSet()
        )
    }

    @Test
    fun `changes made at the same time from several threads are all kept`() = runBlocking {
        val store = SettingsBookmarkStore(
            PropertiesFileSettingsFactory(appData.toString()).create(),
            FakeAppDispatchers(Dispatchers.Default)
        )

        val notes = List(size = 200) { RelativePath("Note $it.md") }

        coroutineScope {
            notes.forEach { note ->
                launch(Dispatchers.Default) { store.update(VAULT) { it.toggled(note) } }
            }
        }

        assertEquals(notes.toSet(), store.read(VAULT).paths.toSet())
    }

    private fun store(): SettingsBookmarkStore = SettingsBookmarkStore(
        PropertiesFileSettingsFactory(appData.toString()).create(),
        dispatchers
    )

    companion object {
        private const val TEMP_PREFIX = "notekea-bookmarks"
        private const val VAULT = "/home/ana/Personal Notes"
        private val PATHS = listOf(
            "Recipes/Café con leche.md",
            "Projects",
            "attachments/Arepas plate.png",
            "Notes with spaces.md"
        )
    }
}
