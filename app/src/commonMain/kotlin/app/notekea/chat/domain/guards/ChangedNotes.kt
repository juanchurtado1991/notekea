package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.NamedFolders
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.notes.domain.RelativePath

internal object ChangedNotes {
    fun of(steps: List<PlannedStep>, state: TurnState): List<RelativePath> = steps
        .filter { it.kind != ActionKind.WRITE_FROM_NOTES }
        .flatMap { step ->
            val named = step.notes + listOfNotNull(step[ActionField.NOTE])
            named.mapNotNull { state.turn.noteNamed(it) } + inFolderOf(step, state)
        }.distinct()

    private fun inFolderOf(step: PlannedStep, state: TurnState): List<RelativePath> {
        val named = step[ActionField.FOLDER]?.takeIf { step.kind.isOnNote } ?: return emptyList()
        val folder = NamedFolders.holding(named, state.turn.notes).singleOrNull() ?: return emptyList()
        return state.turn.notes
            .map { it.file.path }
            .filter { it.isMarkdown && it.isWithin(folder) }
    }
}
