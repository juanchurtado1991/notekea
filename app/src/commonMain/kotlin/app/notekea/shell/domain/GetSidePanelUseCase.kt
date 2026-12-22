package app.notekea.shell.domain

import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences
import app.notekea.editor.domain.EditorPreferencesStore

/** How the right side panel was left, its width clamped; shown on a first run. */
class GetSidePanelUseCase(private val editorPreferencesStore: EditorPreferencesStore) {
    suspend operator fun invoke(): SidePanelPreferences = editorPreferencesStore.sidePanel().let {
        it.copy(SidePanelPreferences.clampWidth(it.widthDp))
    }
}
