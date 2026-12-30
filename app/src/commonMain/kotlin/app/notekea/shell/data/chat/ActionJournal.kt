package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.DonePlan
import app.notekea.core.notes.domain.RelativePath

internal class ActionJournal {
    val created = mutableListOf<RelativePath>()
    val changed = mutableListOf<RelativePath>()
    val moved = mutableListOf<Pair<RelativePath, RelativePath>>()
    val trashed = mutableListOf<RelativePath>()

    val undoSteps = mutableListOf<suspend (vaultPath: String) -> Boolean>()

    val madeTexts = mutableMapOf<RelativePath, String>()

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
