package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.writing.PastedText

/** An end with nothing behind it: a question the frame already answers, or a proposal with no change in it. */
internal object NeedlessEnd {
    /** A question asked back: what the frame settles is never right to ask of a question. */
    fun askedBackOf(state: TurnState): String? = NOT_ASKED_BACK.takeIf {
        isSettled(state) && state.kind == WorkKind.ASK
    }

    /**
     * A question when the frame says the task leaves nothing open (my two budgets, the Venezuelan recipes, "Ana
     * Torres"): asked again, it is asked, as it may lack something no tool finds.
     */
    fun askedOf(state: TurnState): String? = NOT_ASKED.takeIf {
        isSettled(state) && state.kind != WorkKind.ASK
    }

    /** A proposal with no change added, in a work that changes. */
    fun emptyOf(state: TurnState): String? {
        val canChange = state.tools.tools.any { it.effect == ToolEffect.PROPOSES }

        return NOTHING_ADDED.takeIf {
            canChange && state.turn.work.changes
                .isEmpty()
        }
    }

    /**
     * An answer to a request read as a change, with none made: told once, as it may say why it cannot be done. Of a
     * message that goes on with one before ("gracias!!"), the change may be that one's.
     */
    fun answeredOf(state: TurnState): String? {
        val isAsked = state.reading
            ?.changes
            .orEmpty()
            .isNotEmpty() && PastedText.GOES_ON !in state.task

        val canChange = state.tools.tools.any { it.effect == ToolEffect.PROPOSES }
        val isLeft = state.kind in CHANGING && state.turn.work.changes
            .isEmpty()

        return ONLY_ANSWERED.takeIf {
            isAsked &&
                canChange &&
                isLeft
        }
    }

    private val CHANGING = setOf(WorkKind.WRITE, WorkKind.ORGANIZE)

    // With no frame, nothing says a question is needless.
    private fun isSettled(state: TurnState): Boolean = state.frame?.isOpen == false

    private const val NOT_ASKED =
        "(Not asked: the task names what it means, all of them, so there is nothing to choose. Do it with " +
            "what the tools found. Ask only if something it needs cannot be found.)"

    private const val NOT_ASKED_BACK =
        "(Not asked: the task is a question, and nothing in it is left open. Answer it with what the tools found, " +
            "and say plainly what the notes do not hold.)"

    private const val ONLY_ANSWERED =
        "(Not done: the task asks for a change, and an answer changes nothing. Call the tool of each change, then " +
            "propose. If it cannot be done, answer again and say why.)"

    private const val NOTHING_ADDED =
        "(Nothing is added to the proposal yet, so there is nothing to confirm. Call the tool of each " +
            "change first (write_note for a note to write), then propose.)"
}
