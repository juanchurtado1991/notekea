package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.writing.PastedText

/** An end with nothing behind it: a question with nothing to ask, or an answer or a proposal with no change made. */
internal object NeedlessEnd {
    /**
     * A question with nothing to ask: the frame leaves nothing open, or the pages are read. For good of a question the
     * task itself is, or once the pages are read ("which source shall I use?" is rarely right); any other is asked
     * when asked again, as it may lack something no tool finds.
     */
    fun askedOf(state: TurnState): Hold? {
        // With no frame, nothing says a question is needless.
        val isSettled = state.frame?.isOpen == false

        val hasPages = state.turn.web.pagesRead
            .isNotEmpty()

        return when {
            isSettled && state.kind == WorkKind.ASK -> Hold(NOT_ASKED_BACK, isForGood = true)
            isSettled && state.told.add(Told.SETTLED_QUESTION) -> Hold(NOT_ASKED)
            hasPages -> Hold(NOT_ASKED_OF_PAGES, isForGood = true)
            else -> null
        }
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
                PastedText.GOES_ON !in state.task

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

    private val CHANGING = setOf(WorkKind.WRITE, WorkKind.ORGANIZE)

    private const val NOT_ASKED =
        "(Not asked: the task names what it means, all of them, so there is nothing to choose. Do it with " +
            "what the tools found. Ask only if something it needs cannot be found.)"

    private const val NOT_ASKED_BACK =
        "(Not asked: the task is a question, and nothing in it is left open. Answer it with what the tools found, " +
            "and say plainly what the notes do not hold.)"

    private const val NOT_ASKED_OF_PAGES =
        "(Not asked: the pages are read, and the person waits for what they say. Do the task with what the " +
            "tools found, and say plainly what the pages do not hold.)"

    private const val ONLY_ANSWERED =
        "(Not done: the task asks for a change, and an answer changes nothing. Call the tool of each change, then " +
            "propose. If it cannot be done, answer again and say why.)"

    private val NOTE_ONLY_ANSWERED =
        "(Not done: the task asks for a note, and an answer writes nothing. For a new note, call " +
            "${ChangeTools.writeNote.name} with the pages' addresses among the notes; to a note the task names, " +
            "${ChangeTools.append.name} what the pages say, each with its link; then ${ProposeTool.NAME}.)"

    private const val NOTHING_ADDED =
        "(Nothing is added to the proposal yet, so there is nothing to confirm. Call the tool of each " +
            "change first (write_note for a note to write), then propose.)"
}
