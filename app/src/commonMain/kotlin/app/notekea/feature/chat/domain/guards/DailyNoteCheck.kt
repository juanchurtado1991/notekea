package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.feature.chat.domain.turn.TurnState

internal class DailyNoteCheck(private val settings: VaultSettingsReader?) {
    private val dailyNotes = DailyNotes()

    suspend fun isAt(note: RelativePath, state: TurnState): Boolean {
        val today = state.turn.today ?: return false
        val daily = settings?.dailyNotesOrDefault(state.turn.vaultPath) ?: return false
        return dailyNotes.dateOf(note, daily) == today
    }
}
