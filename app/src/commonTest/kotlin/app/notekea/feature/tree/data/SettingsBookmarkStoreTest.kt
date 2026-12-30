package app.notekea.feature.tree.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.tree.domain.bookmarks.Bookmarks
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class SettingsBookmarkStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settings = MapSettings()
    private val store = SettingsBookmarkStore(settings, FakeAppDispatchers(testDispatcher))

    @Test
    fun `each vault keeps its own bookmarks in order, names with spaces and accents included`() =
        runTest(testDispatcher) {
            val notes = Bookmarks(
                listOf(
                    "Recipes/Café con leche.md",
                    "Welcome.md",
                    "Recipes"
                ).map(::RelativePath)
            )

            store.update(NOTES) { notes }

            store.update(WORK) { Bookmarks(listOf(RelativePath("Clients"))) }

            assertEquals(
                listOf(
                    notes,
                    Bookmarks(listOf(RelativePath("Clients"))),
                    Bookmarks()
                ),
                listOf(
                    store.read(NOTES),
                    store.read(WORK),
                    store.read("/new")
                )
            )
        }

    @Test
    fun `no bookmarks left removes the vault's key`() = runTest(testDispatcher) {
        store.update(NOTES) { Bookmarks(listOf(RelativePath("Welcome.md"))) }

        store.update(NOTES) { Bookmarks() }

        assertEquals(emptySet(), settings.keys)
    }

    companion object {
        private const val NEW_VAULT = "/home/ana/New"
        private const val NOTES = "/home/ana/Notes"
        private const val WORK = "/home/ana/Work"
    }
}
