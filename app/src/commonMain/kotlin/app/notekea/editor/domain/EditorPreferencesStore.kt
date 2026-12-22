package app.notekea.editor.domain

import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences

/** Keeps the editor's choices between notes and runs, for every vault. */
interface EditorPreferencesStore {
    suspend fun sidePanel(): SidePanelPreferences

    suspend fun setSidePanel(preferences: SidePanelPreferences)
}
