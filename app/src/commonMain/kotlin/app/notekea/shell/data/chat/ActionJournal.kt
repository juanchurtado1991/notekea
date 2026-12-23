package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.DonePlan
import app.notekea.core.notes.domain.RelativePath

/** What one plan did, and how to take it back, newest last. */
internal class ActionJournal {
    val created = mutableListOf<RelativePath>()
    val changed = mutableListOf<RelativePath>()
    val moved = mutableListOf<Pair<RelativePath, RelativePath>>()
    val trashed = mutableListOf<RelativePath>()

    /** Each takes back one change, and says whether it could. */
    val undoSteps = mutableListOf<suspend (vaultPath: String) -> Boolean>()

    /** The text each note the plan made had when made: Undo trashes it only while it still has that text. */
    val madeTexts = mutableMapOf<RelativePath, String>()

    /** [from] went to [to]: what the plan made or changed there before is told at its new place. */
    fun recordMove(from: RelativePath, to: RelativePath) {
        moved += from to to

        listOf(created, changed).forEach { paths ->
            paths.indices.forEach { paths[it] = paths[it].rebased(from, to) }
        }
    }

    fun plan(id: Long): DonePlan = DonePlan(
        id,
        created.toList(),
        changed.distinct(),
        moved.toList(),
        trashed.toList(),
        created.firstOrNull()
            ?: changed.lastOrNull { it.isChart }
            ?: moved.lastOrNull()?.second?.takeIf { it.isMarkdown },
        undoSteps.isNotEmpty()
    )
}
