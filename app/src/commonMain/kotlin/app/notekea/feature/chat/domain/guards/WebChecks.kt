package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.WholeWord
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.loop.web.WebAsked
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.understand.WorkKind
import app.notekea.feature.chat.domain.understand.Writes

internal object WebChecks {
    suspend fun detailsSearched(call: ToolCall, state: TurnState): String? {
        val query = call.text(WebSearchTool.QUERY)

        val named = noteNamedIn(folded(query), state.turn.notes.map { it.file.path }) ?: return null

        val contact = state.turn.wordsFor(WordsQuestions.CONTACT, query)
        if (contact?.isEmpty() == true) return null

        val note = named.bare()

        return "(Not searched: a person's phone, address or email is never looked up on the web. Answer from the " +
            "note $note, or say the notes do not hold it.)"
    }

    // Refused every time: searching the web for the person's own note would send its words out.
    suspend fun ownNoteSearched(call: ToolCall, state: TurnState): String? {
        val query = folded(call.text(WebSearchTool.QUERY))

        val owned = state
            .turn
            .notes
            .map { it.file.path }
            .filter { isNamedIn(query, it) }
            .ifEmpty {
                return null
            }.let { named ->
                val own = state.turn.wordsFor(WordsQuestions.OWN_SEARCHED) ?: return@let named
                named.filter { isNamedIn(folded(own), it) }
            }

        if (owned.isEmpty()) return null

        val notes = owned.joinToString { it.bare() }

        return "(Not searched: the task means the person's own note, $notes, not a page of the web. Read it and " +
            "answer from it; when two notes share its name, ask which.)"
    }

    fun pagesOf(state: TurnState): List<String> = (WebAsked.pagesOf(state.task) + state.turn.web.readable).distinct()

    fun isSearchDue(state: TurnState): Boolean {
        val canSearch = state.tools[WebSearchTool.NAME] != null && Move.SEARCH_WEB !in state.banned
        val isSearched = state.hasMade(WebSearchTool.NAME) || state.hasMade(FetchTool.NAME)

        return state.isWeb &&
            canSearch &&
            !isSearched &&
            WebAsked.pagesOf(state.task).isEmpty()
    }

    fun isOnlyNamed(state: TurnState): Boolean =
        state.kind == WorkKind.ORGANIZE &&
            !state.isWeb &&
            state.writes == Writes.NOTHING

    fun isClipped(state: TurnState): Boolean = state.turn.work.changes.any {
        it.kind == ActionKind.CLIP_URL
    }

    private fun noteNamedIn(
        query: String,
        notes: List<RelativePath>
    ): RelativePath? = notes.firstOrNull { isNamedIn(query, it) }

    private fun isNamedIn(query: String, path: RelativePath): Boolean {
        val title = folded(path.nameWithoutExtension)
        val isSpecific = title.length >= SPECIFIC_TITLE && ' ' in title

        return isSpecific && WholeWord.of(title).containsMatchIn(query)
    }

    private fun folded(text: String): String = TextFolder.fold(text).trim()

    // A one-word title ("Home") is too often just a word of what is searched.
    private const val SPECIFIC_TITLE = 8
}
