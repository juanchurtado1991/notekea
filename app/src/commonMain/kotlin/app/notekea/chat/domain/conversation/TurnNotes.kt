package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.NoteFileName
import app.notekea.core.notes.domain.ChartFile

/**
 * The notes a turn worked on, the ones a follow-up's "that note" means (dogfood 2026-12-07: "ahora formatea esa nota"
 * after a recipe was written changed another note): those it wrote or changed, or those its answer cited.
 */
object TurnNotes {
    private val WRITTEN = setOf(ProposalOutcome.DONE, ProposalOutcome.PROPOSED)

    /** Their paths without extension, or a new note's title; a chart by its file, `.canvas`, so it is told apart. */
    fun of(turn: ChatTurn): List<String> {
        val proposal = turn.proposal?.takeIf {
            it.outcome in WRITTEN
        }

        // A note written from others is the new one: its sources are what it read, not what it changed (the user
        // suite, 2026-12-09: "now format that note" after a summary of Dune rewrote Books/Dune itself). A new note
        // by its file's name, as its title is written to the file.
        val changed = proposal?.changes.orEmpty().flatMap { change ->
            val title = change
                .title
                ?.takeIf { change.kind != ActionKind.CREATE_CHART }
                ?.let { NoteFileName.of(title = it) }

            val isFrom = change.kind == ActionKind.WRITE_FROM_NOTES
            val notes = if (isFrom) emptyList() else change.notes.map { it.bare() }
            notes + listOfNotNull(title)
        }

        // What it wrote or changed is what "that note" means; what it cited only when it changed no note (a chart
        // drawn from a recipe leaves the recipe meant).
        val cited = turn.sources.map { it.note.bare() }

        val isNoteChanged = changed.any {
            !it.endsWith(suffix = ChartFile.EXTENSION)
        }

        return (if (isNoteChanged) changed else changed + cited).distinct()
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
