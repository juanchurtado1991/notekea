package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.LineMatch
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.WorkKind

/** An end with nothing behind it: a question with nothing to ask, or an answer to a change asked and not made. */
internal object NeedlessEnd {
    /**
     * Whether nothing is left to ask the person: the turn only answers, and its frame leaves nothing open, the person
     * was asked, or its pages are read. A note the model only guessed settles nothing.
     */
    fun hasNothingToAsk(state: TurnState): Boolean {
        val isAnswering = state.kind in ANSWERING && !canChange(state)
        val frame = state.frame

        val isSettled =
            frame != null &&
                !frame.isGuessed &&
                (!frame.isOpen || frame.isAsked)

        val hasPages = state.turn.web.pagesRead
            .isNotEmpty()

        return isAnswering && (isSettled || (hasPages && frame?.isOpen != true))
    }

    /** A question the person answered already, or one between notes the one the task means is among. */
    fun askedOf(call: ToolCall, state: TurnState): String? {
        val frame = state.frame ?: return null
        val options = AskUserTool.optionsOf(call)

        val isRepeated =
            frame.isAsked &&
                options.isNotEmpty() &&
                options.none { LineMatch.of(frame.options, it) == LineMatch.None }

        if (isRepeated) return ANSWERED

        val meant = frame.takeIf { !it.isOpen && !it.isGuessed }?.meant ?: return null
        val offered = options.map { state.turn.noteNamed(it) }
        val isSettled = meant in offered && null !in offered

        return if (isSettled) "(Not asked: the task means ${meant.bare()}. Do it with that note.)" else null
    }

    /**
     * An answer to a request that asks for a change or a note, with none made: "I have added these ideas to your note".
     * Told once, as it may say why it cannot be done.
     */
    fun answeredOf(state: TurnState): String? = when {
        !isUnmade(state) -> null
        isChangeAsked(state) || state.tools[ChangeTools.writeNote.name] == null -> ONLY_ANSWERED
        else -> NOTE_ONLY_ANSWERED
    }

    /** Whether the request asks for a change or a note and the turn has added none. */
    fun isUnmade(state: TurnState): Boolean = hasNoChange(state) && (isChangeAsked(state) || isNoteAsked(state))

    // Of a message that goes on with one before ("gracias!!"), the change may be that one's.
    private fun isChangeAsked(state: TurnState): Boolean =
        state.kind in CHANGING &&
            canChange(state) &&
            !state.reading?.changes.isNullOrEmpty() &&
            state.task.earlier == null

    // Of a turn that reads the web and may write what it says.
    private fun isNoteAsked(state: TurnState): Boolean =
        state.tools[FetchTool.NAME] != null &&
            canChange(state) &&
            state.writes?.isInNote == true

    private fun canChange(state: TurnState): Boolean = state.tools.tools.any { it.effect == ToolEffect.PROPOSES }

    private fun hasNoChange(state: TurnState): Boolean = state.turn.work.changes
        .isEmpty()

    private val ANSWERING = setOf(WorkKind.ASK, WorkKind.WEB)
    private val CHANGING = setOf(WorkKind.WRITE, WorkKind.ORGANIZE)

    private const val ANSWERED = "(Not asked: the person answered that already. Go by their answer.)"

    private const val ONLY_ANSWERED =
        "(Not done: the task asks for a change, and an answer changes nothing. Call the tool of each change, then " +
            "propose. If it cannot be done, answer again and say why.)"

    private val NOTE_ONLY_ANSWERED =
        "(Not done: the task asks for a note, and an answer writes nothing. For a new note, call " +
            "${ChangeTools.writeNote.name} with the pages' addresses among the notes; to a note the task names, " +
            "${ChangeTools.append.name} what the pages say, each with its number; then ${ProposeTool.NAME}.)"
}
