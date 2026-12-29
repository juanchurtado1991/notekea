package app.notekea.chat.domain.guards

import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.templates.DailyNotes

/** The daily notes of the vault, as its settings place and name them. They are read each time. */
internal class DailyNoteCheck(private val settings: VaultSettingsReader?) {
    private val dailyNotes = DailyNotes()

    /** Whether [note] is today's. */
    suspend fun isAt(note: RelativePath, state: TurnState): Boolean {
        val today = state.turn.today ?: return false
        return datesOf(listOf(note), state)[note] == today
    }

    /** The day of each of [notes] that is a daily note. */
    suspend fun datesOf(notes: List<RelativePath>, state: TurnState): Map<RelativePath, CalendarDate> {
        val daily = settings?.dailyNotesOrDefault(state.turn.vaultPath) ?: return emptyMap()
        return notes.mapNotNull { note -> dailyNotes.dateOf(note, daily)?.let { note to it } }.toMap()
    }
}
