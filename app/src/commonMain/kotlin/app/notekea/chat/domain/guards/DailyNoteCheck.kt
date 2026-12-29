package app.notekea.chat.domain.guards

import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.templates.DailyNotes

/** Whether a note is today's daily note, as the vault's settings place and name it. They are read each time. */
internal class DailyNoteCheck(private val settings: VaultSettingsReader?) {
    private val dailyNotes = DailyNotes()

    suspend fun isAt(note: RelativePath, state: TurnState): Boolean {
        val today = state.turn.today ?: return false
        val daily = settings?.dailyNotesOrDefault(state.turn.vaultPath) ?: return false
        return dailyNotes.dateOf(note, daily) == today
    }
}
