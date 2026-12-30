package app.notekea.editor.domain

import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences

interface EditorPreferencesStore {
    suspend fun sidePanel(): SidePanelPreferences

    suspend fun setSidePanel(preferences: SidePanelPreferences)
}
