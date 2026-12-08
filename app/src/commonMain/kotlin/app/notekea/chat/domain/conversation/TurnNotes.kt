package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.plan.ActionKind

/**
 * The notes a turn worked on, the ones a follow-up's "that note" means (dogfood 2026-12-07: "ahora formatea esa nota"
 * after a recipe was written changed another note): those it wrote or changed, then those its answer cited.
 */
object TurnNotes {
    private val WRITTEN = setOf(ProposalOutcome.DONE, ProposalOutcome.PROPOSED)

    /** Their paths without extension, or a new note's title; a chart by its file, `.canvas`, so it is told apart. */
    fun of(turn: ChatTurn): List<String> {
        val proposal = turn.proposal?.takeIf {
            it.outcome in WRITTEN
        }

        val changed = proposal?.changes.orEmpty().flatMap { change ->
            val title = change.title.takeIf { change.kind != ActionKind.CREATE_CHART }
            change.notes.map { it.bare() } + listOfNotNull(title)
        }

        val cited = turn.sources.map { it.note.bare() }
        return (changed + cited).distinct()
    }
}
