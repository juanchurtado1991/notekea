package app.notekea.chat.presentation.model

import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.conversation.ProposalOutcome
import app.notekea.chat.domain.conversation.ProposedChange
import app.notekea.chat.domain.conversation.TurnItem

/**
 * A [ChatEntry] as a turn of the conversation, and back (`docs/agent-loop.md`, step 3): what it looked up, what it
 * proposed and how that ended, and what it said. A turn shown again is the entry of a finished turn.
 */
internal object EntryTurns {
    fun turnOf(entry: ChatEntry): ChatTurn {
        val calls = entry.moves.map { line ->
            TurnItem.Call(name = line.move, target = line.target, isChange = line.isChange)
        }

        val proposal = entry.action?.let { proposalOf(action = it) } ?: entry.proposal

        val said = ChatTurn.saidOf(
            answer = entry.answer,
            sources = entry.sources,
            pages = entry.pages
        )

        // Still being answered when it is kept: closed there, the app shows it as stopped.
        return ChatTurn(
            question = entry.question,
            scope = entry.scope,
            outcome = entry.outcome ?: TurnOutcome.STOPPED,
            items = calls + listOfNotNull(proposal) + said,
            scopeName = entry.scopeName,
            feedback = entry.feedback
        )
    }

    fun entryOf(turn: ChatTurn, id: Long): ChatEntry = ChatEntry(
        id = id,
        question = turn.question,
        scope = turn.scope,
        step = ChatStep.DONE,
        answer = turn.answer,
        sources = turn.sources,
        pages = turn.pages,
        scopeName = turn.scopeName,
        outcome = turn.outcome,
        error = null,
        moves = turn.calls.map { call ->
            AgentMoveLine(move = call.name, target = call.target, isChange = call.isChange)
        },
        proposal = turn.proposal,
        feedback = turn.feedback
    )

    // Nothing proposed and nothing refused is no proposal: what it found or showed is all.
    private fun proposalOf(action: ChatAction): TurnItem.Proposal? {
        val isNone = action.steps.isEmpty() && action.problem == null
        if (isNone) return null

        val outcome = when (action.status) {
            ActionStatus.DONE, ActionStatus.FINISHED -> ProposalOutcome.DONE
            ActionStatus.PROPOSED, ActionStatus.RUNNING -> ProposalOutcome.PROPOSED
            ActionStatus.UNDONE -> ProposalOutcome.UNDONE
            ActionStatus.CANCELLED, ActionStatus.REPLACED -> ProposalOutcome.CANCELLED
            ActionStatus.FAILED -> ProposalOutcome.FAILED
        }

        return TurnItem.Proposal(
            changes = action.steps.map { changeOf(step = it) },
            outcome = outcome,
            problem = action.problem?.toString()
        )
    }

    // A chart is kept by its file, so it is drawn again in its place later, and by its text as the chat wrote it, a
    // line each joined as its chains are ("A -> B; C"), since its file is JSON (the dogfood round of 2026-12-08).
    private fun changeOf(step: ActionStep): ProposedChange {
        val isChart = step.kind == ActionKind.CREATE_CHART
        val written = if (isChart) step.text else step.content.firstOrNull()?.text
        val notes = if (isChart) step.content.map { it.path } else step.notes
        val lineBreak = if (isChart) CHAINS else " "

        return ProposedChange(
            kind = step.kind,
            notes = notes,
            start = written
                .orEmpty()
                .take(n = ProposedChange.START_CHARS)
                .replace(oldValue = "\n", newValue = lineBreak),
            title = step.title,
            property = step.property
        )
    }

    private const val CHAINS = "; "
}
