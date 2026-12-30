package app.notekea.graph.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.graph.domain.GraphPreferences
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsGraphPreferencesStoreTest {
    private val dispatcher = StandardTestDispatcher()
    private val settings = MapSettings()
    private val store = SettingsGraphPreferencesStore(settings, FakeAppDispatchers(dispatcher))

    @Test
    fun `every folder left out comes back, one named with a space too`() = runTest(dispatcher) {
        val preferences = GraphPreferences(setOf("Archive", " ", "Café"))

        store.write(VAULT, preferences)

        assertEquals(preferences, store.read(VAULT))
    }

    @Test
    fun `no folder left out leaves nothing kept`() = runTest(dispatcher) {
        store.write(VAULT, GraphPreferences(setOf("Archive")))

        store.write(VAULT, GraphPreferences())

        assertEquals(emptySet(), settings.keys)

        assertEquals(GraphPreferences(), store.read(VAULT))
    }

    private companion object {
        const val VAULT = "/home/ana/Notes"
    }
}
