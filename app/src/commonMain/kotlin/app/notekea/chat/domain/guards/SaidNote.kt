package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.change.WordRun
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder

/**
 * Whether the request says by itself which note a change is to, so that nothing is marked nor asked: it writes the
 * note's whole name, of two words or more, as one alone may be any word of it. Two notes said so are a doubt still.
 * What the text added says names no note, and one that is not in the request as it is leaves nothing known.
 */
internal object SaidNote {
    /** Whether the request of [state] says [note], the one [steps] change, and no other. */
    fun isSaid(note: RelativePath, steps: List<PlannedStep>, state: TurnState): Boolean {
        val said = besideAdded(steps, state.task.newest.request) ?: return false
        val notes = state.turn.lookedNotes.map { it.file.path }
        val named = notes.filter { TextFolder.words(it.nameWithoutExtension).size > 1 && isNamed(it, said) }
        return named.singleOrNull() == note
    }

    private fun isNamed(note: RelativePath, said: String): Boolean = WordRun.isIn(note.nameWithoutExtension, said)

    // The [request] without the texts of [steps]; null when it does not write one of them.
    private fun besideAdded(steps: List<PlannedStep>, request: String): String? = steps
        .mapNotNull { it[ActionField.TEXT] }
        .map { TextFolder.fold(LineMarks.of(it.trim()).text) }
        .filter { it.isNotEmpty() }
        .fold(TextFolder.fold(request) as String?) { left, added ->
            left?.takeIf { added in it }?.replace(added, " ")
        }
}
