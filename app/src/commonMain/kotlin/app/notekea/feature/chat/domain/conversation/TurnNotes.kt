package app.notekea.feature.chat.domain.conversation

import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.ChatTurn
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.NoteFileName

object TurnNotes {
    private val WRITTEN = setOf(ProposalOutcome.DONE, ProposalOutcome.PROPOSED)

    fun of(turn: ChatTurn, files: Collection<RelativePath>): List<TurnNote> {
        val proposal = turn.proposal?.takeIf {
            it.outcome in WRITTEN
        }

        val there = if (proposal?.outcome == ProposalOutcome.DONE) files else emptyList()

        // A note written from others: the new one is "that note", not its sources.
        val changed = proposal?.changes.orEmpty().flatMap { change ->
            val title = change
                .title
                ?.takeIf { change.kind != ActionKind.CREATE_CHART }
                ?.let { NoteFileName.of(it) }
                ?.let { if (change.kind in ActionKind.NEW_FILES) madeAs(it, change.made, there) else it }

            val isFrom = change.kind == ActionKind.WRITE_FROM_NOTES
            val notes = if (isFrom) emptyList() else change.notes.map { TurnNote(it.bare()) }
            notes + listOfNotNull(title?.let { TurnNote(it, true) })
        }

        val cited = turn.sources.map { TurnNote(it.note.bare()) }

        val isNoteChanged = changed.any {
            !it.path.endsWith(ChartFile.EXTENSION)
        }

        return (if (isNoteChanged) changed else changed + cited).distinctBy { it.path }
    }

    private fun madeAs(title: String, made: List<RelativePath>, files: Collection<RelativePath>): String {
        val file = made.singleOrNull() ?: made.firstOrNull { it.nameWithoutExtension == title }
        if (file != null && file in files) return file.bare()

        val name = file?.nameWithoutExtension ?: title
        return files.singleOrNull { it.nameWithoutExtension == name }?.bare() ?: file?.bare() ?: title
    }

    fun propertiesOf(turn: ChatTurn): List<String> = turn
        .proposal
        ?.changes
        .orEmpty()
        .filter { it.kind == ActionKind.SET_PROPERTY }
        .mapNotNull { it.property }
        .distinct()
}
