package app.notekea.shell.domain

import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences
import app.notekea.editor.domain.EditorPreferencesStore

/** Remembers how the right side panel was left, its width clamped. */
class SaveSidePanelUseCase(private val editorPreferencesStore: EditorPreferencesStore) {
    suspend operator fun invoke(preferences: SidePanelPreferences) = editorPreferencesStore.setSidePanel(
        preferences.copy(
            SidePanelPreferences.clampWidth(preferences.widthDp)
        )
    )
}
