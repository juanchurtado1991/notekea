package app.notekea.shell.data.chat

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.RenameEntryUseCase
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.entries
import app.notekea.feature.chat.domain.actions.renamed

/** Trashing goes last: the system's trash cannot give entries back, so a later failure could not be undone. */
internal object TrashLast {
    fun ordered(steps: List<ActionStep>): List<ActionStep> {
        // A trash a later step names stays in place: "trash Ideas, then make a new Ideas" needs it first.
        val deferred = steps
            .indices
            .filter {
                steps[it].kind == ActionKind.TRASH
            }.filterNot { isNamedLater(steps, it) }
            .toSet()

        if (deferred.isEmpty()) return steps

        val trashed = deferred.flatMap { steps[it].entries }

        // An entry inside a trashed folder goes with it; trashing it again would fail.
        val outermost = trashed.distinct().filterNot { path ->
            trashed.any {
                it != path && path.isWithin(it)
            }
        }

        val kept = steps.filterIndexed { index, _ ->
            index !in deferred
        }

        return kept + ActionStep(ActionKind.TRASH, outermost)
    }

    private fun isNamedLater(steps: List<ActionStep>, index: Int): Boolean {
        val trashed = steps[index].entries

        return steps
            .drop(n = index + 1)
            .filter { it.kind != ActionKind.TRASH }
            .flatMap { namedBy(it) }
            .any { named ->
                trashed.any { it.overlaps(named) }
            }
    }

    private fun RelativePath.overlaps(other: RelativePath): Boolean = isWithin(other) || other.isWithin(this)

    private fun namedBy(step: ActionStep): List<RelativePath> {
        val drafts = step.content.map { it.path }
        val places = listOfNotNull(step.folder, step.target, step.template, renamedTo(step))
        return (step.notes + drafts + places).filterNot { it.isRoot }
    }

    // A rename's new name counts too: the old entry must be trashed first or the name is taken.
    private fun renamedTo(step: ActionStep): RelativePath? {
        if (step.kind != ActionKind.RENAME) return null
        val from = step.renamed ?: return null
        val title = step.title?.takeIf { it.isNotBlank() } ?: return null
        return RenameEntryUseCase.targetOf(from, title)
    }
}
