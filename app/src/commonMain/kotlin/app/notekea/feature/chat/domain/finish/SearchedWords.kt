package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.frame.FrameWords
import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.chat.domain.language.ReplyLines
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.app.DateTool
import app.notekea.feature.chat.domain.tools.app.DaysTool
import app.notekea.feature.chat.domain.tools.change.AcceptedAnswer
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.TaskPart
import app.notekea.feature.chat.domain.turn.TurnSetup
import app.notekea.feature.chat.domain.turn.TurnState

/** A web search never sends words from notes or chat unless the person sees the exact query and agrees. */
internal class SearchedWords(
    private val webQueryOf: suspend (words: String) -> String?,
    private val replyLines: ReplyLines?
) {
    sealed interface Search {
        data class Sent(val call: ToolCall) : Search

        data class Shown(val asked: AgentStep.Asked) : Search

        data class Refused(val told: String) : Search
    }

    suspend fun of(call: ToolCall, state: TurnState): Search {
        val query = WebSearchTool.writtenIn(call)
        val answer = answerIn(state)
        val agreed = answer?.takeIf { !it.isTyped || isAgreed(it, state) }?.options?.single()
        val isDeclined = answer != null && agreed == null

        val earlier = if (isDeclined) emptyList() else state.context.searched
        val said = (earlier + saidIn(state) + listOfNotNull(agreed)).joinToString("\n")
        val added = TextFolder.missingIn(said, query)
        val hidden = privateIn(query, added, state)
        val isHarmless = hidden.isEmpty() && (readIn(state).isEmpty() || isOfPages(added, state))
        if (added.isEmpty() || (!isDeclined && isHarmless)) return Search.Sent(call)

        val isAskable =
            hidden.isNotEmpty() && answer == null && state.turn.web.canSearch
        val asked = if (isAskable && needsThem(state)) askedOf(call, state) else null

        return when {
            asked != null -> Search.Shown(asked)
            isDeclined -> Search.Refused(REFUSED)
            state.told.add(Told.SEARCH_REWRITTEN) -> Search.Sent(rewritten(call, state, agreed))
            hidden.isEmpty() -> withoutAdded(query, said, call, state)
            else -> Search.Refused(REFUSED)
        }
    }

    // A yes that also names part of the query ("yes, but without Ana") is no yes.
    private suspend fun isAgreed(answer: TaskPart.Answered, state: TurnState): Boolean {
        val named = FrameWords.of(answer.answer) intersect FrameWords.of(answer.options.single())
        return named.isEmpty() && AcceptedAnswer.isOnlyYes(answer, state.turn)
    }

    private fun withoutAdded(query: String, said: String, call: ToolCall, state: TurnState): Search {
        val known = "$said\n${pagesOf(state)}"

        val kept = TextFolder.WORD
            .replace(query) { word -> word.value.takeIf { TextFolder.missingIn(known, it).isEmpty() }.orEmpty() }
            .replace(StringPatterns.WHITESPACE, " ")
            .trim()

        return if (FrameWords.of(kept).isEmpty()) {
            Search.Refused(REFUSED)
        } else {
            Search.Sent(ToolCall(call.name, mapOf(WebSearchTool.QUERY to kept)))
        }
    }

    private fun saidIn(state: TurnState): String {
        val memory = TurnSetup.searchingOf(state.task.words, state.memory).map { it.text }

        val days = state.turn.work.days.values
            .map { it.iso }

        return (memory + days + state.context.today + state.task.request).joinToString("\n")
    }

    private fun privateIn(query: String, added: List<String>, state: TurnState): List<String> {
        if (added.isEmpty()) return emptyList()

        val names = namesIn(state).filter { name ->
            TextFolder.words(name).isNotEmpty() && TextFolder.missingIn(query, name).isEmpty()
        }

        val chat = state.context.history.flatMap { listOf(it.question, it.reply) }
        val shown = (readIn(state) + chat + names).joinToString("\n")
        return added - TextFolder.missingIn(shown, added.joinToString(" ")).toSet()
    }

    private fun namesIn(state: TurnState): List<String> {
        val context = state.context
        val notes = context.notes + context.lastNotes + context.changedToday + context.folders
        val shown = notes + listOfNotNull(context.openNote, context.latestNote)
        return shown.map { RelativePath.withoutMarkdownExtension(it.substringAfterLast('/')) }.distinct()
    }

    private fun readIn(state: TurnState): List<String> {
        val read = state.found.filter { it.isResult && it.call?.name !in OF_NO_NOTE }.map { it.text }

        val entries = state.frame
            ?.targets
            .orEmpty()
            .flatMap { it.entries }
            .map { it.line }

        return read + entries + listOfNotNull(state.task.file, state.task.kept)
    }

    private fun isOfPages(added: List<String>, state: TurnState): Boolean =
        TextFolder.missingIn(pagesOf(state), added.joinToString(" ")).isEmpty()

    private fun pagesOf(state: TurnState): String = state.found
        .filter { it.isOf(WebSearchTool.NAME) || it.isOf(FetchTool.NAME) }
        .joinToString("\n") { it.text }

    private suspend fun needsThem(state: TurnState): Boolean = state.turn.wordsFor(WordsQuestions.UNNAMED) != ""

    private suspend fun askedOf(call: ToolCall, state: TurnState): AgentStep.Asked? {
        val lines = replyLines ?: return null
        val query = state.tools[call.name]?.targetOf(call, state.turn) ?: return null
        return AgentStep.Asked(lines.maySearch(ReplyLanguage.named(state.context.language)), listOf(query))
    }

    private suspend fun answerIn(state: TurnState): TaskPart.Answered? {
        val questions = replyLines?.let { lines -> ReplyLanguage.entries.map { lines.maySearch(it) } }.orEmpty()

        return state.task.newest.after
            .filterIsInstance<TaskPart.Answered>()
            .lastOrNull { it.question in questions }
    }

    private suspend fun rewritten(call: ToolCall, state: TurnState, agreed: String?): ToolCall {
        val words = state.task.words
        val query = agreed ?: webQueryOf(words) ?: words.replace('\n', ' ')
        return ToolCall(call.name, mapOf(WebSearchTool.QUERY to query))
    }

    private companion object {
        val OF_NO_NOTE = setOf(WebSearchTool.NAME, FetchTool.NAME, DateTool.NAME, DaysTool.NAME)

        const val REFUSED = "(Not searched: a search says only what the request says, never what the notes or the " +
            "earlier chat do. Answer from what you have, and say what it does not hold.)"
    }
}
