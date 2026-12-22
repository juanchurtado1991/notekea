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
        settings,
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `the side panel is shown at its default width, open, until it is changed, which is remembered`() =
        runTest(testDispatcher) {
            val firstRun = store.sidePanel()

            store.setSidePanel(CHANGED)

            val nextStore = SettingsEditorPreferencesStore(
                settings,
                FakeAppDispatchers(testDispatcher)
            )

            assertEquals(
                SidePanelPreferences(widthDp = 340, isVisible = true) to CHANGED,
                firstRun to nextStore.sidePanel()
            )
        }

    @Test
    fun `a panel an older version left on the Inspector opens on the chat, the only thing it holds now`() = runTest(
        testDispatcher
    ) {
        settings.putString("editor.side_panel_folded", "OUTLINE,NOTE_INFO")
        settings.putString("editor.side_panel_mode", "INSPECTOR")
        settings.putString("editor.side_panel_connections", "LINKED")

        assertEquals(
            SidePanelPreferences(),
            store.sidePanel()
        )
    }

    private companion object {
        val CHANGED = SidePanelPreferences(420, false)
    }
}
