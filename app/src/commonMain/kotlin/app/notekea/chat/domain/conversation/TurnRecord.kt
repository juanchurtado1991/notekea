package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.actions.ActionKind

/**
 * What the chat did in a turn, as the model reads it later: what it looked up, what it proposed and how that ended,
 * and whether a note's text came from the person's notes or from the model alone. Without it a "did you make that
 * up?" would be answered from the vault, citing the made-up note.
 */
object TurnRecord {
    /** Starts every record, and tells the model the turn was its own work. */
    const val MARK = "(A record of what I, the assistant, did for this request; not an answer from the notes.)"

    private val WRITTEN = setOf(ProposalOutcome.DONE, ProposalOutcome.PROPOSED)

    fun of(turn: ChatTurn): String? {
        val calls = turn.calls
        val proposal = turn.proposal
        val isEmpty = calls.isEmpty() && proposal == null
        if (isEmpty) return null

        // What it looked up alone: a change tried is the proposal's, and an attempt it replaced, read back here,
        // would come back in the next turn ("Cooked? -> Cook more", dropped from the chart, drawn again).
        val read = calls
            .filterNot { it.isChange }
            .map { "${it.name} ${it.target}" }
            .distinct()

        val looked = if (read.isEmpty()) "I looked nothing up." else "I looked up: ${read.joinToString()}."

        val status = when (proposal?.outcome) {
            null -> "I proposed no change."
            ProposalOutcome.DONE -> "The person confirmed it and it was done."
            ProposalOutcome.PROPOSED -> "I proposed it on a card; the person has not confirmed it."
            ProposalOutcome.FAILED -> proposal.problem?.let { "It was not done: $it." } ?: "It was not done."
            ProposalOutcome.CANCELLED -> "The person cancelled it."
            ProposalOutcome.UNDONE -> "It was done, then the person undid it."
        }

        // What was never proposed or done wrote nothing: its steps would read as notes that exist.
        val isWritten = proposal?.outcome in WRITTEN

        val written = proposal?.changes.orEmpty()

        val changes = if (isWritten) {
            written.joinToString("") { "\n- ${changeOf(it)}" }
        } else {
            " No note was written or changed."
        }

        return "$MARK\n$looked $status$changes"
    }

    private fun changeOf(change: ProposedChange): String {
        val name = change.title ?: change.notes.joinToString { it.nameWithoutExtension }

        // A chart's folder, as make_chart takes it: drawn again with its title there, it is that chart changed.
        val place = change
            .notes
            .singleOrNull()
            ?.parent
            ?.takeIf {
                change.kind == ActionKind.CREATE_CHART && !it.isRoot
            }?.let { " Its folder: ${it.value}." }
            .orEmpty()

        val origin = when {
            change.isGiven -> {
                " Its text is the person's own, as they gave it: I wrote none of it."
            }

            change.kind == ActionKind.CREATE_NOTE -> {
                " Its text I wrote myself from the request alone, without reading any note or document: it is " +
                    "my own example, not the person's data."
            }

            change.kind == ActionKind.WRITE_FROM_NOTES -> {
                val read = change.notes.map { it.name } + change.pages

                " I read ${read.joinToString()} and wrote its text from what they say: it " +
                    "is taken from them, not made up."
            }

            else -> {
                ""
            }
        }

        val text = change
            .start
            .takeIf { it.isNotBlank() }
            ?.let { " It starts: $it" }
            .orEmpty()

        return "${change.kind.written} \"$name\".$place$origin$text"
    }
}
