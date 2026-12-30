package app.notekea.shell.data.chat

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.DonePlan

internal class ActionJournal {
    val created = mutableListOf<RelativePath>()
    val changed = mutableListOf<RelativePath>()
    val moved = mutableListOf<Pair<RelativePath, RelativePath>>()
    val trashed = mutableListOf<RelativePath>()

    val undoSteps = mutableListOf<UndoStep>()

    val madeTexts = mutableMapOf<RelativePath, String>()

    /** Each note changed, as the plan last left it. */
    val leftTexts = mutableMapOf<RelativePath, String>()

    fun undoable(name: String, takeBack: suspend (vaultPath: String) -> Boolean) {
        undoSteps += UndoStep(name, takeBack)
    }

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
