package app.notekea.chat.presentation.model

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.DonePlan
import app.notekea.chat.domain.actions.FoundNotes

/**
 * What the chat did, or proposes, for a request that is not a question (3.8, 3.9): the tables it [found], the steps it
 * [shown] at once, the [steps] on the card, those the person [left] out of it (unchecked, by index) and, once done,
 * what was [done]; or the [problem] that stopped it.
 */
data class ChatAction(
    val status: ActionStatus,
    val found: List<FoundNotes> = emptyList(),
    val shown: List<ActionStep> = emptyList(),
    val steps: List<ActionStep> = emptyList(),
    val done: DonePlan? = null,
    val problem: ActionProblem? = null,
    val left: Set<Int> = emptySet()
) {
    /**
     * A request that only showed a note ("abre la nota de Python") leaves nothing to go on with: the next message is
     * its own (the developer, 2026-12-14). A change made still may be ("sapiens también" after the five-star books
     * were moved, held-out 15; "agenda: …" after the meeting note, held-out 20).
     */
    val isOver: Boolean get() = shown.isNotEmpty()

    /** The steps Do it makes: those still checked. */
    val chosen: List<ActionStep> get() = steps.filterIndexed { index, _ ->
        index !in left
    }
}
