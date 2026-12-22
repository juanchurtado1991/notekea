package app.notekea.tree.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.domain.TreePreferences
import app.notekea.tree.domain.TreeSort
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsTreePreferencesStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settings = MapSettings()
    private val store = SettingsTreePreferencesStore(
        settings,
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `each vault remembers its own expanded folders and the sort is shared`() = runTest(
        testDispatcher
    ) {
        val notes = TreePreferences(
            setOf(path("Projects"), path("Projects/Garden")),
            TreeSort.MODIFIED
        )

        store.write(NOTES, notes)

        store.write(
            WORK,
            TreePreferences(
                setOf(path("Clients")),
                TreeSort.MODIFIED
            )
        )

        assertEquals(
            listOf(
                notes,
                TreePreferences(setOf(path("Clients")), TreeSort.MODIFIED)
            ),
            listOf(store.read(NOTES), store.read(WORK))
        )
    }

    @Test
    fun `a vault never seen starts collapsed and sorted by name`() = runTest(
        testDispatcher
    ) {
        assertEquals(
            TreePreferences.DEFAULT,
            store.read(NOTES)
        )
    }

    @Test
    fun `collapsing everything removes the key and an unknown sort falls back to name`() = runTest(
        testDispatcher
    ) {
        store.write(
            NOTES,
            TreePreferences(
                setOf(path("Projects")),
                TreeSort.NAME
            )
        )

        store.write(NOTES, TreePreferences.DEFAULT)

        settings.putString("tree.sort", "SIZE")

        assertEquals(
            setOf("tree.sort", "tree.sidebar.width", "tree.sidebar.collapsed"),
            settings.keys
        )

        assertEquals(
            TreePreferences.DEFAULT,
            store.read(NOTES)
        )
    }

    @Test
    fun `the vault key is a stable FNV-1a hash of its path`() = runTest(testDispatcher) {
        store.write(
            "a",
            TreePreferences(setOf(path("x")), TreeSort.NAME)
        )

        assertEquals(
            setOf(
                "tree.af63dc4c8601ec8c.expanded",
                "tree.sort",
                "tree.sidebar.width",
                "tree.sidebar.collapsed"
            ),
            settings.keys
        )
    }

    @Test
    fun `the sidebar width and visibility are kept, and a width out of bounds is clamped`() = runTest(
        testDispatcher
    ) {
        store.write(
            NOTES,
            TreePreferences.DEFAULT.copy(
                sidebarWidthDp = 320,
                isSidebarCollapsed = true
            )
        )

        val kept = store.read(WORK)

        settings.putInt("tree.sidebar.width", 5_000)

        assertEquals(
            listOf(320 to true, TreePreferences.MAX_SIDEBAR_WIDTH_DP to true),
            listOf(kept, store.read(NOTES)).map {
                it.sidebarWidthDp to it.isSidebarCollapsed
            }
        )
    }

    private fun path(value: String): RelativePath = RelativePath(value)

    companion object {
        private const val NOTES = "/home/ana/Notes"
        private const val WORK = "/home/ana/Work"
    }
}
