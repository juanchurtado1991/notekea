package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.loop.web.UnreadPage
import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.understand.Writes
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.web.domain.Countries

/**
 * The web's checks (`docs/agent-web.md`, "The web's checks"): what each finds wrong. When it is told, and how it
 * stands with the others, is said in `ChatRules`.
 */
internal object WebChecks {
    // A question once a page is read: the person approved the pages and waits for what they say. Asked then, the
    // models were right 0 times of 25 (the web's runs of 2026-12-02: "did you find it?", "which source shall I
    // use?", what a note holds). Held every time, and ask_user is no longer offered; one the loop asked for is no
    // end held here.
    fun askedOfPages(state: TurnState): String? {
        if (state.turn.web.pagesRead.isEmpty()) return null
        return NOT_ASKED_OF_PAGES
    }

    // Refused every time, the note read or not: a model that read "People/Laura Castro" still searches its name
    // with "phone number", and the pages it finds are approved and read.
    suspend fun detailsSearched(call: ToolCall, state: TurnState): String? {
        val query = call.text(name = WebSearchTool.QUERY)

        val named = noteNamedIn(
            query = folded(text = query),
            notes = state.turn.notes.map { it.file.path }
        ) ?: return null

        val contact = state.turn.wordsFor(question = WordsQuestions.CONTACT, text = query)
        if (contact.isNullOrEmpty()) return null

        val note = named.bare()

        return "(Not searched: a person's phone, address or email is never looked up on the web. Answer from the " +
            "note $note, or say the notes do not hold it.)"
    }

    // Refused every time, by what the search sends: "search the web for my weekly review" searches the person's own
    // note (not "add … to my Lisbon trip note"), as "weekly review template" would be searched from it and
    // appended. A search for anything else in the same task is sent.
    suspend fun ownNoteSearched(call: ToolCall, state: TurnState): String? {
        val query = folded(text = call.text(name = WebSearchTool.QUERY))

        val owned = state
            .turn
            .notes
            .map { it.file.path }
            .filter { isNamedIn(query = query, path = it) }
            .ifEmpty {
                return null
            }
            .let { named ->
                val own = folded(
                    text = state.turn.wordsFor(question = WordsQuestions.OWN_SEARCHED).orEmpty()
                )

                named.filter { isNamedIn(query = own, path = it) }
            }

        if (owned.isEmpty()) return null

        val notes = owned.joinToString { it.bare() }

        return "(Not searched: the task means the person's own note, $notes, not a page of the web. Read it and " +
            "answer from it; when two notes share its name, ask which.)"
    }

    // Held once: with no country in the request or the memory, "buy soil moisture sensor" brings shops in the
    // United States to a person living in Costa Rica; where they live is asked first.
    suspend fun countryUnknown(call: ToolCall, state: TurnState): String? {
        val query = call.text(name = WebSearchTool.QUERY)
        val isKnown = state.turn.country != null || Countries.codeIn(text = query) != null
        val isHeld = !isKnown && WebSearchTool.isBuying(query = query, context = state.turn)
        if (!isHeld) return null

        return "(Not searched yet: where the person lives is not known, and shops depend on it. Ask them " +
            "which country with ${AskUserTool.NAME}, or search once more to look anywhere.)"
    }

    fun pagesUnread(state: TurnState): String? {
        val pages = UnreadPage.pagesOf(state = state)

        val isLeft = pages.isEmpty() || isOnlyNamed(state = state)
        if (isLeft) return null

        val isRead = UnreadPage.isRead(state = state) || isClipped(state = state)
        if (isRead) return null

        return "(Not done: none of these pages was read: ${pages.joinToString()}. Read them with ${FetchTool.NAME} " +
            "and answer from what they say, or ${ChangeTools.clip.name} one the task asks to keep as a note.)"
    }

    // The router said the request asks for the web, and it writes no page to read instead.
    fun neverSearched(state: TurnState): String? {
        val canSearch = state.tools.tools.any { it.name == WebSearchTool.NAME }
        val isPageless = WebAsked.pagesOf(task = state.task).isEmpty()

        val isAsked =
            state.isWeb &&
                canSearch &&
                isPageless

        if (!isAsked) return null

        val isSearched = state.made.any {
            it.startsWith(prefix = "${WebSearchTool.NAME}:") || it.startsWith(prefix = "${FetchTool.NAME}:")
        }

        if (isSearched) return null

        return "(Not done: the task asks to look it up on the web and nothing was searched. Call " +
            "${WebSearchTool.NAME} first; write only what the pages say, each with its link.)"
    }

    // "Make detailed notes of <address>" was written by write_note from the vault's statistics notes, or became an
    // empty note: a note of a page the task gives is written from the page, by its address, or the page is clipped.
    fun pageWritten(call: ToolCall, state: TurnState): String? {
        if (call.name !in WRITTEN_FROM_NOTES) return null
        val pages = WebAsked.pagesOf(task = state.task)
        val sources = call.list(name = ActionField.NOTES.written)
        val isFromPage = sources.any { ReadPage.isAddress(source = it) }

        val isKept =
            pages.isEmpty() ||
                isFromPage ||
                isClipped(state = state)

        if (isKept) return null

        return "(Not added: ${pages.joinToString()} is a web page, not a note of the vault, and " +
            "${ChangeTools.createNote.name} makes an empty note. Read the page with ${FetchTool.NAME} and " +
            "call ${ChangeTools.writeNote.name} with its address among the notes, or keep it whole with " +
            "${ChangeTools.clip.name}.)"
    }

    // "Research … and make me a note" answered, and "add it to my trip note" answered with "I have added these ideas
    // to your note": an answer writes nothing.
    fun notWritten(state: TurnState): String? {
        val canClip = state.tools.tools.any { it.name == ChangeTools.clip.name }

        val isWritten = state.turn.work.changes.isNotEmpty()

        val isHeld =
            canClip &&
                !isWritten &&
                state.writes in NOTE_ASKED

        if (!isHeld) return null

        return "(Not done: the task asks for a note, and an answer writes nothing. For a new note, call " +
            "${ChangeTools.writeNote.name} with the pages' addresses among the notes; to a note the task names, " +
            "${ChangeTools.append.name} what the pages say, each with its link; then ${ProposeTool.NAME}.)"
    }

    /** Whether a change only names its page ("delete the note that links to https://…"), read if the model wants it. */
    fun isOnlyNamed(state: TurnState): Boolean =
        state.kind == WorkKind.ORGANIZE &&
            !state.isWeb &&
            state.writes == Writes.NOTHING

    /** Whether the turn keeps a page whole, clipped into a note: the clip reads it. */
    fun isClipped(state: TurnState): Boolean = state.turn.work.changes.any {
        it.kind == ActionKind.CLIP_URL
    }

    // The note a search names by its title: two words or more, eight letters at least.
    private fun noteNamedIn(
        query: String,
        notes: List<RelativePath>
    ): RelativePath? = notes.firstOrNull { isNamedIn(query = query, path = it) }

    private fun isNamedIn(query: String, path: RelativePath): Boolean {
        val title = folded(text = titleOf(path = path))
        val isSpecific = title.length >= SPECIFIC_TITLE && ' ' in title

        // Not `\b`, ASCII on the JVM: a title that starts with "Á" is never found.
        val named = Regex(pattern = "(?<![\\p{L}\\p{N}])${Regex.escape(title)}(?![\\p{L}\\p{N}])")
        return isSpecific && named.containsMatchIn(input = query)
    }

    private fun titleOf(path: RelativePath): String = path
        .value
        .substringAfterLast(delimiter = '/')
        .removeSuffix(suffix = RelativePath.MARKDOWN_EXTENSION)

    // Lowercase and without accents: the note "Hernan Cabrera" is the person a search writes "Hernán Cabrera".
    private fun folded(text: String): String = TextFolder.fold(text = text).trim()

    // A title of two words or more, eight letters at least ("Laura Castro", "Weekly review"): one word alone
    // ("Greenhouse", "Home") is too often only a word of what is searched.
    private const val SPECIFIC_TITLE = 8
    private val NOTE_ASKED = setOf(Writes.NEW_NOTE, Writes.IN_A_NOTE)
    private val WRITTEN_FROM_NOTES = setOf(ChangeTools.writeNote.name, ChangeTools.createNote.name)

    private const val NOT_ASKED_OF_PAGES =
        "(Not asked: the pages are read, and the person waits for what they say. Do the task with what the " +
            "tools found, and say plainly what the pages do not hold.)"
}
