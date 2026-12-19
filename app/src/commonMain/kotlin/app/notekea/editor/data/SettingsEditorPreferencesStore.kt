package app.notekea.editor.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences
import app.notekea.editor.domain.EditorPreferencesStore
import com.russhwolf.settings.Settings
import kotlinx.coroutines.withContext

/**
 * [EditorPreferencesStore] on Multiplatform Settings, the same keys for all vaults, all under `editor.`: the side
 * panel's width, whether it is visible, its mode (the inspector when the name is unknown) and its folded
 * sections (names of other versions left out), and whether the properties are expanded.
 */
class SettingsEditorPreferencesStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : EditorPreferencesStore {
    override suspend fun sidePanel(): SidePanelPreferences = withContext(context = dispatchers.io) {
        SidePanelPreferences(
            widthDp = settings.getInt(
                key = SIDE_PANEL_WIDTH_KEY,
                defaultValue = SidePanelPreferences.DEFAULT_WIDTH_DP
            ),
            isVisible = settings.getBoolean(key = SIDE_PANEL_VISIBLE_KEY, defaultValue = true)
        )
    }

    override suspend fun setSidePanel(preferences: SidePanelPreferences) = withContext(
        context = dispatchers.io
    ) {
        settings.putInt(key = SIDE_PANEL_WIDTH_KEY, value = preferences.widthDp)

        settings.putBoolean(key = SIDE_PANEL_VISIBLE_KEY, value = preferences.isVisible)
    }

    companion object {
        private const val SIDE_PANEL_VISIBLE_KEY = "editor.side_panel_visible"
        private const val SIDE_PANEL_WIDTH_KEY = "editor.side_panel_width"
    }
}
