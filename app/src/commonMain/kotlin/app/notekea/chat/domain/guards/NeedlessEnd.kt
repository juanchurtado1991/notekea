package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.WorkKind

/** An end with nothing behind it: a question with nothing to ask, or an answer or a proposal with no change made. */
internal object NeedlessEnd {
    /**
     * Whether nothing is left to ask the person: the turn only answers, and its frame leaves nothing open, the person was
     * asked, or its pages are read. A note the model only guessed settles nothing.
     */
    fun hasNothingToAsk(state: TurnState): Boolean {
        val isAnswering = state.kind in ANSWERING && !canChange(state)
        val frame = state.frame
        val isSettled = frame != null && !frame.isGuessed && (!frame.isOpen || frame.isAsked)

        val hasPages = state.turn.web.pagesRead
            .isNotEmpty()

        return isAnswering && (isSettled || (hasPages && frame?.isOpen != true))
    }

    /** A question between notes the one the task means is among, once it is settled. */
    fun askedOf(call: ToolCall, state: TurnState): String? {
        val meant = state.frame
            ?.takeIf { !it.isOpen && !it.isGuessed }
            ?.meant
            ?: return null

        val offered = AskUserTool.optionsOf(call).map { state.turn.noteNamed(it) }
        val isSettled = meant in offered && null !in offered

        return if (isSettled) "(Not asked: the task means ${meant.bare()}. Do it with that note.)" else null
    }

    /** A proposal with no change added, in a work that changes. */
    fun emptyOf(state: TurnState): String? = NOTHING_ADDED.takeIf { canChange(state) && hasNoChange(state) }

    /**
     * An answer to a request that asks for a change or a note, with none made: "I have added these ideas to your note".
     * Told once, as it may say why it cannot be done.
     */
    fun answeredOf(state: TurnState): String? {
        if (!hasNoChange(state)) return null

        // Of a message that goes on with one before ("gracias!!"), the change may be that one's.
        val isChange =
            state.kind in CHANGING &&
                canChange(state) &&
                !state.reading?.changes.isNullOrEmpty() &&
                state.task.earlier == null

        val isNote = state.tools[ChangeTools.clip.name] != null && state.writes?.isInNote == true

        return when {
            isChange -> ONLY_ANSWERED
            isNote -> NOTE_ONLY_ANSWERED
            else -> null
        }
    }

    private fun canChange(state: TurnState): Boolean = state.tools.tools.any { it.effect == ToolEffect.PROPOSES }

    private fun hasNoChange(state: TurnState): Boolean = state.turn.work.changes
        .isEmpty()

    private val ANSWERING = setOf(WorkKind.ASK, WorkKind.WEB)
    private val CHANGING = setOf(WorkKind.WRITE, WorkKind.ORGANIZE)

    private const val ONLY_ANSWERED =
        "(Not done: the task asks for a change, and an answer changes nothing. Call the tool of each change, then " +
            "propose. If it cannot be done, answer again and say why.)"

    private val NOTE_ONLY_ANSWERED =
        "(Not done: the task asks for a note, and an answer writes nothing. For a new note, call " +
            "${ChangeTools.writeNote.name} with the pages' addresses among the notes; to a note the task names, " +
            "${ChangeTools.append.name} what the pages say, each with its number; then ${ProposeTool.NAME}.)"

    private const val NOTHING_ADDED =
        "(Nothing is added to the proposal yet, so there is nothing to confirm. Call the tool of each " +
            "change first (write_note for a note to write), then propose.)"
}
