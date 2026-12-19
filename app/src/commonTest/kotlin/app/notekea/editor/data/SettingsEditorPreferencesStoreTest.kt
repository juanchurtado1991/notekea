package app.notekea.editor.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsEditorPreferencesStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settings = MapSettings()
    private val store = SettingsEditorPreferencesStore(
        settings = settings,
        dispatchers = FakeAppDispatchers(dispatcher = testDispatcher)
    )

    @Test
    fun `the side panel is shown at its default width, open, until it is changed, which is remembered`() =
        runTest(context = testDispatcher) {
            val firstRun = store.sidePanel()

            store.setSidePanel(preferences = CHANGED)

            val nextStore = SettingsEditorPreferencesStore(
                settings = settings,
                dispatchers = FakeAppDispatchers(dispatcher = testDispatcher)
            )

            assertEquals(
                expected = SidePanelPreferences(widthDp = 340, isVisible = true) to CHANGED,
                actual = firstRun to nextStore.sidePanel()
            )
        }

    @Test
    fun `a panel an older version left on the Inspector opens on the chat, the only thing it holds now`() =
        runTest(
            context = testDispatcher
        ) {
            settings.putString(key = "editor.side_panel_folded", value = "OUTLINE,NOTE_INFO")
            settings.putString(key = "editor.side_panel_mode", value = "INSPECTOR")
            settings.putString(key = "editor.side_panel_connections", value = "LINKED")

            assertEquals(
                expected = SidePanelPreferences(),
                actual = store.sidePanel()
            )
        }

    private companion object {
        val CHANGED = SidePanelPreferences(widthDp = 420, isVisible = false)
    }
}
