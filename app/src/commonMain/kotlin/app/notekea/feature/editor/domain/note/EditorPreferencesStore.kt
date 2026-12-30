package app.notekea.feature.editor.domain.note

import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences

interface EditorPreferencesStore {
    suspend fun sidePanel(): SidePanelPreferences

    suspend fun setSidePanel(preferences: SidePanelPreferences)
}
