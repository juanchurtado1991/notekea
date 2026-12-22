package app.notekea.tree.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.domain.Bookmarks
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Each vault's bookmarks kept in the app settings, in order, and gone when none are left. */
class SettingsBookmarkStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settings = MapSettings()
    private val store = SettingsBookmarkStore(
        settings,
        FakeAppDispatchers(testDispatcher)
    )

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

            store.write(NOTES, notes)

            store.write(
                WORK,
                Bookmarks(listOf(RelativePath("Clients")))
            )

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
        store.write(
            NOTES,
            Bookmarks(listOf(RelativePath("Welcome.md")))
        )

        store.write(NOTES, Bookmarks())

        assertEquals(emptySet(), settings.keys)
    }

    companion object {
        private const val NEW_VAULT = "/home/ana/New"
        private const val NOTES = "/home/ana/Notes"
        private const val WORK = "/home/ana/Work"
    }
}
