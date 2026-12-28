package app.notekea.chat.domain.finish

import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.app.DateTool
import app.notekea.chat.domain.tools.app.DaysTool
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.TaskPart
import app.notekea.chat.domain.turn.TurnSetup
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder

/**
 * What a web search may send: nothing the model saw in the notes or earlier in the chat that the request does not say.
 * Such a query is written again from the request alone ([webQueryOf]), and when the request needs those words the
 * person is shown the exact query once, and sends it by its button.
 */
internal class SearchedWords(
    private val webQueryOf: suspend (words: String) -> String?,
    private val replyLines: ReplyLines?
) {
    /** What becomes of a call to search. */
    sealed interface Search {
        data class Sent(val call: ToolCall) : Search

        data class Shown(val asked: AgentStep.Asked) : Search

        data class Refused(val told: String) : Search
    }

    suspend fun of(call: ToolCall, state: TurnState): Search {
        val query = WebSearchTool.writtenIn(call)
        val added = TextFolder.missingIn(saidIn(state), query)
        val hidden = privateIn(query, added, state)
        val isSent = hidden.isEmpty() && (readIn(state).isEmpty() || isOfPages(added, state))
        if (isSent) return Search.Sent(call)

        val answer = answerIn(state)
        val isAskable =
            hidden.isNotEmpty() && answer == null && state.turn.web.canSearch
        val asked = if (isAskable && needsThem(state)) askedOf(call, state) else null

        return when {
            asked != null -> Search.Shown(asked)
            state.told.add(Told.SEARCH_REWRITTEN) -> Search.Sent(rewritten(call, state, answer))
            else -> Search.Refused(REFUSED)
        }
    }

    // What a query may say with no question: what the person typed, the day, and what they had remembered for it.
    private fun saidIn(state: TurnState): String {
        val memory = TurnSetup.searchingOf(state.task.words, state.memory).map { it.text }

        val days = state.turn.work.days.values
            .map { it.iso }

        return (memory + days + state.context.today + state.task.request).joinToString("\n")
    }

    // Those of [added] that the notes read or the chat write, or that are of a note's or a folder's name [query] writes
    // whole: a word it shares with a longer name says nothing of it.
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

    // The person's own text the model was shown this turn: what its calls gave of the notes, and what came with the
    // request.
    private fun readIn(state: TurnState): List<String> {
        val read = state.found.filter { it.isResult && it.call?.name !in OF_NO_NOTE }.map { it.text }

        val entries = state.frame
            ?.targets
            .orEmpty()
            .flatMap { it.entries }
            .map { it.line }

        return read + entries + listOfNotNull(state.task.file, state.task.kept)
    }

    // Whether the pages this turn found write all of [added].
    private fun isOfPages(added: List<String>, state: TurnState): Boolean {
        val pages = state.found.filter { it.isOf(WebSearchTool.NAME) || it.isOf(FetchTool.NAME) }
        return TextFolder.missingIn(pages.joinToString("\n") { it.text }, added.joinToString(" ")).isEmpty()
    }

    // Whether the request cannot be searched in its own words alone. Not read, it may be.
    private suspend fun needsThem(state: TurnState): Boolean = state.turn.wordsFor(WordsQuestions.UNNAMED) != ""

    private suspend fun askedOf(call: ToolCall, state: TurnState): AgentStep.Asked? {
        val lines = replyLines ?: return null
        val query = state.tools[call.name]?.targetOf(call, state.turn) ?: return null
        return AgentStep.Asked(lines.maySearch(ReplyLanguage.named(state.context.language)), listOf(query))
    }

    // Known by the question, in whichever language it was asked.
    private suspend fun answerIn(state: TurnState): TaskPart.Answered? {
        val questions = replyLines?.let { lines -> ReplyLanguage.entries.map { lines.maySearch(it) } }.orEmpty()

        return state.task.newest.after
            .filterIsInstance<TaskPart.Answered>()
            .lastOrNull { it.question in questions }
    }

    // The query the person agreed to, else one written by a call that sees the request alone, else the request.
    private suspend fun rewritten(call: ToolCall, state: TurnState, answer: TaskPart.Answered?): ToolCall {
        val agreed = answer?.takeUnless { it.isTyped }?.answer
        val words = state.task.words
        val query = agreed ?: webQueryOf(words) ?: words.replace('\n', ' ')
        return ToolCall(call.name, mapOf(WebSearchTool.QUERY to query))
    }

    private companion object {
        // They tell nothing of the notes: the web's own, and the calendar's.
        val OF_NO_NOTE = setOf(WebSearchTool.NAME, FetchTool.NAME, DateTool.NAME, DaysTool.NAME)

        const val REFUSED = "(Not searched: a search says only what the request says, never what the notes or the " +
            "earlier chat do. Answer from what you have, and say what it does not hold.)"
    }
}
