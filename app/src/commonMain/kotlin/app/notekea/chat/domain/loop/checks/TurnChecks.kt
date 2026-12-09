package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.web.WebChecks
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolEffect
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.work.AskUserTool

/**
 * What a call is held back for before it is made, told to the model once each: the loop's checks, in order, each
 * made only when those before it let the call through. Null when the call goes on.
 */
internal object TurnChecks {
    fun heldOf(call: ToolCall, state: TurnState, tool: ChatTool?): String? =
        ORDER.firstNotNullOfOrNull { check -> check(call, state, tool) }

    // In order: a check is made only when those before it let the call through, as some count what they told.
    private val ORDER: List<(ToolCall, TurnState, ChatTool?) -> String?> = listOf(
        // A question whose answers are notes the turn has not read.
        { call, state, _ -> UnreadChoice.of(call, state) },
        // A tool the turn was not given.
        { call, _, tool -> noToolOf(call, tool) },
        // A proposal with no change added.
        { call, state, _ -> emptyProposalOf(call, state) },
        // A question when the frame leaves nothing open.
        { call, state, _ -> needlessQuestionOf(call, state) },
        // A question when the proposal already holds a change.
        { call, state, _ -> proposedQuestionOf(call, state) },
        // The web's own: details of a person, the person's note searched, no country, pages unread.
        { call, state, tool -> WebChecks.heldOf(call, state, tool) },
        // A turn against the one note its frame says the task means.
        { call, state, tool -> FrameChoice.heldOf(call, state, tool) },
        // An answer about several notes with some unread.
        { call, state, _ -> SeveralUnread.heldOf(call, state) },
        // An end where the frame is open.
        { call, state, tool -> UnsettledEnd.heldOf(call, state, tool) },
        // An answer with notes of its topic still unread.
        { call, state, _ -> TopicUnread.heldOf(call, state) },
        // A figure no tool gave.
        { call, state, _ -> AnswerFigures.heldOf(call, state) }
    )

    private fun noToolOf(call: ToolCall, tool: ChatTool?): String? =
        "(No tool \"${call.name}\". Call one of the tools listed.)".takeIf { tool == null }

    // Ended on propose with no change added, in a work that changes: told once, and the call asked again.
    private fun emptyProposalOf(call: ToolCall, state: TurnState): String? {
        val changes = state.tools.tools.any { it.effect == ToolEffect.PROPOSES }

        val isEmpty =
            call.name == ProposeTool.NAME &&
                changes &&
                state.turn.work.changes.isEmpty()

        val isHeld = isEmpty && state.told.add(NOTHING_ADDED)
        return if (isHeld) NOTHING_ADDED else null
    }

    // A question asked when the frame says the task leaves nothing open (my two budgets, the Venezuelan recipes,
    // "Ana Torres"): held back once, the model told to do it; asked again, it is asked, as it may lack something no
    // tool finds. With no frame, nothing says it is needless. Of a question, it is held every time: asking back
    // what the frame settles is never right.
    private fun needlessQuestionOf(call: ToolCall, state: TurnState): String? {
        val isOpen = state.frame?.isOpen ?: true

        val isNeedless =
            call.name == AskUserTool.NAME &&
                !isOpen &&
                !isAskedFor(state = state)

        if (isNeedless && state.kind == WorkKind.ASK) {
            state.told += NO_ASKING
            return NOT_ASKED_BACK
        }

        val isHeld = isNeedless && state.told.add(NOT_ASKED)
        return if (isHeld) NOT_ASKED else null
    }

    // A question asked with a change in the proposal (the user suite, 2026-12-08: the SWOT chart drawn, then "which
    // analysis do you want?"): held back once, the model told to propose; the card is where the person answers.
    // Asked again, or asked for by a tool, it is asked.
    private fun proposedQuestionOf(call: ToolCall, state: TurnState): String? {
        val isProposed =
            call.name == AskUserTool.NAME &&
                state.turn.work.changes.isNotEmpty() &&
                !isAskedFor(state = state)

        val isHeld = isProposed && state.told.add(PROPOSED_ASKED)
        return if (isHeld) PROPOSED_ASKED else null
    }

    // A question the loop itself told the model to ask: where the person lives, which of the notes the task left
    // open, or a change tool's "ask_user when the task does not say". Holding it back leaves the model nothing to
    // do.
    fun isAskedFor(state: TurnState): Boolean {
        val isTold = state.told.any {
            it in ASKED_FOR
        }

        val isLastAsking = state.found.lastOrNull()?.contains(other = AskUserTool.NAME) == true

        return isTold || isLastAsking
    }

    private val ASKED_FOR = setOf(WebChecks.COUNTRY_UNKNOWN, UnsettledEnd.MUST_ASK)

    private const val NOT_ASKED =
        "(Not asked: the task names what it means, all of them, so there is nothing to choose. Do it with " +
            "what the tools found. Ask only if something it needs cannot be found.)"

    // Nothing is left to ask: a question is answered with what the notes hold of it, the web's work with what its
    // pages say (`WebChecks`).
    const val NO_ASKING = "no asking"

    private const val NOT_ASKED_BACK =
        "(Not asked: the task is a question, and nothing in it is left open. Answer it with what the tools found, " +
            "and say plainly what the notes do not hold.)"

    private const val PROPOSED_ASKED =
        "(Not asked: the proposal already holds a change for the task. Add what else the task asks, if anything, " +
            "then call propose: the person sees the changes on a card before anything is done.)"

    private const val NOTHING_ADDED =
        "(Nothing is added to the proposal yet, so there is nothing to confirm. Call the tool of each " +
            "change first (write_note for a note to write), then propose.)"
}
