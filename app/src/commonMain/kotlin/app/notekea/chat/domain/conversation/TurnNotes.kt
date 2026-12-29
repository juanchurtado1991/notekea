package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.NoteFileName
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.RelativePath

/**
 * The notes a turn worked on, the ones a follow-up's "that note" means ("ahora formatea esa nota" after a recipe is
 * written): those it wrote or changed, or those its answer cited.
 */
object TurnNotes {
    private val WRITTEN = setOf(ProposalOutcome.DONE, ProposalOutcome.PROPOSED)

    /** Those of the vault's [files]; a chart by its file, `.canvas`, so it is told apart. */
    fun of(turn: ChatTurn, files: Collection<RelativePath>): List<TurnNote> {
        val proposal = turn.proposal?.takeIf {
            it.outcome in WRITTEN
        }

        // One still on its card is in no file yet: another of its name is not it.
        val there = if (proposal?.outcome == ProposalOutcome.DONE) files else emptyList()

        // A note written from others is the new one: its sources are what it read, not what it changed ("now format
        // that note" after a summary of Dune is the summary, not Books/Dune).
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

        // What it wrote or changed is what "that note" means; what it cited only when it changed no note (a chart
        // drawn from a recipe leaves the recipe meant).
        val cited = turn.sources.map { TurnNote(it.note.bare()) }

        val isNoteChanged = changed.any {
            !it.path.endsWith(ChartFile.EXTENSION)
        }

        return (if (isNoteChanged) changed else changed + cited).distinctBy { it.path }
    }

    // Where the note [made] under the [title] is: moved by hand since, or kept before its file was, it is the only one
    // of [files] with its name; else where it was made, or its title.
    private fun madeAs(title: String, made: List<RelativePath>, files: Collection<RelativePath>): String {
        val file = made.singleOrNull() ?: made.firstOrNull { it.nameWithoutExtension == title }
        if (file != null && file in files) return file.bare()

        val name = file?.nameWithoutExtension ?: title
        return files.singleOrNull { it.nameWithoutExtension == name }?.bare() ?: file?.bare() ?: title
    }

    /**
     * The properties the turn's proposal sets, whatever became of its card: a follow-up's "also" carries on their
     * values, and the card it goes on with is replaced, cancelled or failed.
     */
    fun propertiesOf(turn: ChatTurn): List<String> = turn
        .proposal
        ?.changes
        .orEmpty()
        .filter { it.kind == ActionKind.SET_PROPERTY }
        .mapNotNull { it.property }
        .distinct()
}
