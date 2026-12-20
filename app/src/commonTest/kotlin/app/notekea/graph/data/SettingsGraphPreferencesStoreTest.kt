package app.notekea.graph.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.graph.domain.GraphPreferences
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Each vault's folders left out of the graph, kept in the app settings as the tree keeps its expanded ones. */
class SettingsGraphPreferencesStoreTest {
    private val dispatcher = StandardTestDispatcher()
    private val settings = MapSettings()
    private val store = SettingsGraphPreferencesStore(
        settings = settings,
        dispatchers = FakeAppDispatchers(dispatcher)
    )

    // The code review of 2026-12-20 (X10): a folder named with spaces alone was dropped on reading, as blank.
    @Test
    fun `every folder left out comes back, one named with a space too`() = runTest(dispatcher) {
        val preferences = GraphPreferences(excludedFolders = setOf("Archive", " ", "Café"))

        store.write(vaultPath = VAULT, preferences = preferences)

        assertEquals(
            expected = preferences,
            actual = store.read(vaultPath = VAULT)
        )
    }

    // The code review of 2026-12-20 (X10): no folder left out wrote an empty text, kept for good.
    @Test
    fun `no folder left out leaves nothing kept`() = runTest(dispatcher) {
        store.write(
            vaultPath = VAULT,
            preferences = GraphPreferences(excludedFolders = setOf("Archive"))
        )

        store.write(vaultPath = VAULT, preferences = GraphPreferences())

        assertEquals(expected = emptySet(), actual = settings.keys)

        assertEquals(
            expected = GraphPreferences(),
            actual = store.read(vaultPath = VAULT)
        )
    }

    private companion object {
        const val VAULT = "/home/ana/Notes"
    }
}
