package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.web.KeptPage
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.app.CalculateTool
import app.notekea.chat.domain.tools.app.DaysTool
import app.notekea.chat.domain.tools.app.TallyTool
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.RelativePath

/**
 * The notes and pages a turn must read before it answers and has not: the loop itself reads them. The notes on the
 * topic of one read are not among them: the read gives their lines that write the task's words (`TopicLines`).
 */
internal object MustRead {
    /**
     * Read before the model's next call: a page the turn may read, then the note a task of the web means, the shorter
     * of the two and so the last the context drops.
     */
    fun ahead(state: TurnState): List<ToolCall> = listOfNotNull(
        pageAhead(state)?.let(::fetchOf),
        noteAhead(state)?.let(::readOf)
    )

    /**
     * A call worked out from text not read whole. Of a conclusion: the first of the unread note [call] names, the one
     * the task means when another was read in its place, and the first the search showed. Of a change to a line: the
     * note it is in. It cannot be read before, as only the call says which note the model changes.
     */
    fun concludedOf(call: ToolCall, state: TurnState): Hold? {
        val canRead = state.tools[ReadTool.NAME] != null
        if (!canRead) return null

        val unread = when (call.name) {
            in CONCLUDING -> namedOf(call, state) ?: meantOf(state) ?: searchedOf(state)
            in LINE_CHANGES -> changedOf(call, state).takeIf { false }
            else -> null
        } ?: return null

        val name = unread.note.bare()

        return Hold(
            "(Not done: ${call.name} ${unread.why}. $name is read above, whole: work it out again from it.)",
            listOf(readOf(unread.note))
        )
    }

    /**
     * An answer to a question whose words fit several notes, with some of them unread: they are read in place of asking
     * which ([TaskFrame.isRead]), so an answer from one alone would assume it.
     */
    fun fittingOf(state: TurnState): String? {
        val frame = state.frame?.takeIf { it.isRead } ?: return null
        val unread = frame.notes - state.turn.reads.opened
        if (unread.isEmpty()) return null

        return "(Not done: the task means each of ${namesOf(frame.notes)}, and you have not read " +
            "${namesOf(unread)}. Read it, then answer from all of them.)"
    }

    // The first page the turn may read, while it has read none, once. One kept as a note is read by its clip, unless
    // that one was refused.
    private fun pageAhead(state: TurnState): String? {
        val page = WebChecks.pagesOf(state).firstOrNull() ?: return null
        val isKept = WebChecks.isClipped(state) || KeptPage.isNext(state)

        val isNeedless =
            isKept ||
                state.hasMade(FetchTool.NAME) ||
                WebChecks.isOnlyNamed(state)

        return page.takeIf { !isNeedless && state.told.add(Told.PAGE_AHEAD) }
    }

    // The note a task of the web means, beside a page it may read, once. Not beside a page kept whole, no part of it.
    private fun noteAhead(state: TurnState): RelativePath? {
        val note = state.frame?.meant?.takeIf { state.isWeb } ?: return null

        val isNeedless =
            note in state.turn.reads.opened ||
                WebChecks.pagesOf(state).isEmpty() ||
                KeptPage.isAsked(state)

        return note.takeIf { !isNeedless && state.told.add(Told.NOTE_AHEAD) }
    }

    // A note a conclusion needs and the turn has not read, and what the model is told of it.
    private class Unread(val note: RelativePath, val why: String)

    private fun namedOf(call: ToolCall, state: TurnState): Unread? = UnreadConclusion
        .noteOf(call, state)
        ?.let { Unread(it, "names ${it.bare()}, which you had not read") }

    // Once, as the note named is.
    private fun meantOf(state: TurnState): Unread? = FrameChoice
        .unreadOf(state)
        ?.takeIf { state.told.add(Told.UNREAD_NAMED, it.value) }
        ?.let { Unread(it, "is not from ${it.bare()}, the note the task means, which you had not read") }

    // With nothing read, the first note the search showed, once.
    private fun searchedOf(state: TurnState): Unread? {
        val reads = state.turn.reads
        val shown = state.turn.passages.firstOrNull() ?: return null
        val isFirst = reads.read.isEmpty() && state.told.add(Told.UNREAD_SEARCHED)
        return if (isFirst) Unread(shown.note, "came from search results, which show only part of a note") else null
    }

    // Once, and never of a name several notes share: the model is told so instead (`SharedNames`).
    private fun changedOf(call: ToolCall, state: TurnState): Unread? {
        val name = call.text(ActionField.NOTE.written)
        if (state.turn.sharing(name).isNotEmpty()) return null

        val note = state.turn.lookedNamed(name)?.takeIf { it.isMarkdown } ?: return null
        val isNew = !hasLineOf(note, call, state) && state.told.add(Told.UNREAD_NAMED, note.value)

        return if (isNew) Unread(note, "changes ${note.bare()}, which you had not read") else null
    }

    // Whether the model was given what [call] changes in [note]: the note or a part of it read, the line the frame
    // settled, but for a table's row, which its header explains, or, to tick a task, the note's tasks listed.
    private fun hasLineOf(note: RelativePath, call: ToolCall, state: TurnState): Boolean {
        val settled = state.frame?.entryOf(note)?.line
        val isListed = state.turn.tables.any { table -> table.isTasks && table.rows.any { it.note == note } }

        return note in state.turn.reads.opened ||
            (settled != null && !LineMarks.of(settled).isTableRow) ||
            (isListed && call.name == ChangeTools.completeTask.name)
    }

    private fun namesOf(notes: Collection<RelativePath>): String = notes.joinToString { it.bare() }

    private fun fetchOf(page: String): ToolCall = ToolCall(FetchTool.NAME, mapOf(FetchTool.URL to page))

    private fun readOf(note: RelativePath): ToolCall = ToolCall(ReadTool.NAME, mapOf(ReadTool.NOTE to note.bare()))

    // The calls that conclude from the text found: the answer, and the figures worked out from it.
    private val CONCLUDING = setOf(AnswerTool.NAME, TallyTool.NAME, DaysTool.NAME, CalculateTool.NAME)

    // The calls that change or tick what a note already holds, the line copied by the model: a rewrite is written by
    // the app from the note itself.
    private val LINE_CHANGES = setOf(ChangeTools.changeLine.name, ChangeTools.completeTask.name)
}
