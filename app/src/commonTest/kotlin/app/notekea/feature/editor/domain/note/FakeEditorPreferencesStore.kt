package app.notekea.feature.editor.domain.note

import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences
import kotlinx.coroutines.delay

class FakeEditorPreferencesStore : EditorPreferencesStore {
    val sidePanelSaveMillis = ArrayDeque<Long>()
    var sidePanel = SidePanelPreferences.DEFAULT
    var isSidePanelUnreadable = false

    override suspend fun sidePanel(): SidePanelPreferences {
        check(!isSidePanelUnreadable) { "The side panel cannot be read" }
        return sidePanel
    }

    override suspend fun setSidePanel(preferences: SidePanelPreferences) {
        sidePanelSaveMillis.removeFirstOrNull()?.let { delay(it) }
        sidePanel = preferences
    }
}
