package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.LineMarks
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.loop.web.KeptPage
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.app.CalculateTool
import app.notekea.feature.chat.domain.tools.app.DaysTool
import app.notekea.feature.chat.domain.tools.app.TallyTool
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.turn.TurnState

internal object MustRead {
    fun ahead(state: TurnState): List<ToolCall> = listOfNotNull(
        pageAhead(state)?.let(::fetchOf),
        noteAhead(state)?.let(::readOf)
    )

    fun concludedOf(call: ToolCall, state: TurnState): Hold? {
        val canRead = state.tools[ReadTool.NAME] != null
        if (!canRead) return null

        val unread = when (call.name) {
            in CONCLUDING -> namedOf(call, state) ?: meantOf(state) ?: searchedOf(state)
            in LINE_CHANGES -> changedOf(call, state)
            else -> null
        } ?: return null

        val name = unread.note.bare()

        return Hold(
            "(Not done: ${call.name} ${unread.why}. $name is read above, whole: work it out again from it.)",
            listOf(readOf(unread.note))
        )
    }

    fun fittingOf(state: TurnState): String? {
        val frame = state.frame?.takeIf { it.isRead } ?: return null
        val unread = frame.notes - state.turn.reads.opened
        if (unread.isEmpty()) return null

        return "(Not done: the task means each of ${namesOf(frame.notes)}, and you have not read " +
            "${namesOf(unread)}. Read it, then answer from all of them.)"
    }

    private fun pageAhead(state: TurnState): String? {
        val page = WebChecks.pagesOf(state).firstOrNull() ?: return null
        val isKept = WebChecks.isClipped(state) || KeptPage.isNext(state)

        val isNeedless =
            isKept ||
                state.hasMade(FetchTool.NAME) ||
                WebChecks.isOnlyNamed(state)

        return page.takeIf { !isNeedless && state.told.add(Told.PAGE_AHEAD) }
    }

    private fun noteAhead(state: TurnState): RelativePath? {
        val note = state.frame?.meant?.takeIf { state.isWeb } ?: return null

        val isNeedless =
            note in state.turn.reads.opened ||
                WebChecks.pagesOf(state).isEmpty() ||
                KeptPage.isAsked(state)

        return note.takeIf { !isNeedless && state.told.add(Told.NOTE_AHEAD) }
    }

    private class Unread(val note: RelativePath, val why: String)

    private fun namedOf(call: ToolCall, state: TurnState): Unread? = UnreadConclusion
        .noteOf(call, state)
        ?.let { Unread(it, "names ${it.bare()}, which you had not read") }

    private fun meantOf(state: TurnState): Unread? = FrameChoice
        .unreadOf(state)
        ?.takeIf { state.told.add(Told.UNREAD_NAMED, it.value) }
        ?.let { Unread(it, "is not from ${it.bare()}, the note the task means, which you had not read") }

    private fun searchedOf(state: TurnState): Unread? {
        val reads = state.turn.reads
        val shown = state.turn.passages.firstOrNull() ?: return null
        val isFirst = reads.read.isEmpty() && state.told.add(Told.UNREAD_SEARCHED)
        return if (isFirst) Unread(shown.note, "came from search results, which show only part of a note") else null
    }

    private fun changedOf(call: ToolCall, state: TurnState): Unread? {
        val name = call.text(ActionField.NOTE.written)
        if (state.turn.sharing(name).isNotEmpty()) return null

        val note = state.turn.lookedNamed(name)?.takeIf { it.isMarkdown } ?: return null
        val isNew = !hasLineOf(note, call, state) && state.told.add(Told.UNREAD_NAMED, note.value)

        return if (isNew) Unread(note, "changes ${note.bare()}, which you had not read") else null
    }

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

    private val CONCLUDING = setOf(AnswerTool.NAME, TallyTool.NAME, DaysTool.NAME, CalculateTool.NAME)

    private val LINE_CHANGES = setOf(ChangeTools.changeLine.name, ChangeTools.completeTask.name)
}
