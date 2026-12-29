package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.notes.domain.RelativePath

/** What an addition to a note is, for the marks at the end of a turn ([ChangeMarks], [PlaceMarks]). */
internal object AddedNote {
    /** Whether the turn of [state] only adds: a text or a task, in notes there are. */
    fun isAll(state: TurnState): Boolean = state.turn.work.changes
        .all { it.kind in ActionKind.INTO_TODAY }

    /** Whether [note] is the one of today, which its own name says. */
    fun isToday(note: RelativePath, state: TurnState): Boolean = note.nameWithoutExtension == state.context.today
}
