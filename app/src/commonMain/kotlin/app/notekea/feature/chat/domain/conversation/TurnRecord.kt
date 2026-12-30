package app.notekea.feature.chat.domain.conversation

import app.notekea.feature.chat.domain.ChatTurn
import app.notekea.feature.chat.domain.actions.ActionKind

object TurnRecord {
    const val MARK = "(A record of what I, the assistant, did for this request; not an answer from the notes.)"

    private val PARTIAL = setOf(ProposalOutcome.PART_DONE, ProposalOutcome.PART_UNDONE)
    private val WRITTEN = setOf(ProposalOutcome.DONE, ProposalOutcome.PROPOSED)

    fun of(turn: ChatTurn): String? {
        val calls = turn.calls
        val proposal = turn.proposal
        val isEmpty = calls.isEmpty() && proposal == null
        if (isEmpty) return null

        // Only lookups: a replaced attempt read back here would return in the next turn.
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
            ProposalOutcome.PART_DONE -> "It was not finished, and part of it stayed done, in: ${proposal.problem}."
            ProposalOutcome.CANCELLED -> "The person cancelled it."
            ProposalOutcome.UNDONE -> "It was done, then the person undid it."
            ProposalOutcome.PART_UNDONE -> "It was done, then the person undid it, but ${proposal.problem}."
        }

        // A change never proposed or done is left out, or its notes would read as existing.
        val isWritten = proposal?.outcome in WRITTEN

        val written = proposal?.changes.orEmpty()

        val changes = when {
            isWritten -> written.joinToString("") { "\n- ${changeOf(it)}" }
            proposal?.outcome in PARTIAL -> ""
            else -> " No note was written or changed."
        }

        return "$MARK\n$looked $status$changes"
    }

    private fun changeOf(change: ProposedChange): String {
        val name = change.title ?: change.notes.joinToString { it.nameWithoutExtension }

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
