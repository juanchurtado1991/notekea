package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.loop.frame.FrameWords
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.plan.UrlsNamed
import app.notekea.core.notes.domain.TextFolder

/**
 * What a request asks of the web by what it writes (`docs/agent-web.md`): the pages whose address it writes, and
 * whether it asks for a note, so a note written from the web is not left as an answer.
 */
internal object WebAsked {
    // A note asked for: "write a note", "make detailed notes of", "add it to my trip note", "hazme una nota", "guarda
    // esta página como nota", "add them to my reading list".
    private val NOTE_ASKED = Regex(
        pattern = "\\b(make|write|take|save|keep|turn|add|put|haz|hazme|hacer|guarda|guardar|agrega|agregar|añade|" +
            "añadir|crea|crear|escribe|pon)\\b[^.?!\\n]{0,80}\\b(notes?|notas?|reading list|lista de lectura)\\b",
        option = RegexOption.IGNORE_CASE
    )

    // Labelled word lists, accents folded. Writing is asked by where it goes, never by a verb alone: "how to add a
    // column in excel" asks nothing kept. A verb kept somewhere the person owns ("add them to my trip", "resume esta
    // página en una nota"), one with the thing as its object ("guárdalo", "save it", "… and add that to the garden
    // plan"), or an own note updated.
    private val KEPT_SOMEWHERE = Regex(
        pattern = "\\b(add|append|put|save|store|write|clip|include|insert|summari[sz]e|agreg\\w*|anad\\w*|pon\\w*|" +
            "guard\\w*|met\\w*|inclu\\w*|escrib\\w*|resum\\w*|recort\\w*)\\b[^.?!\\n]{0,60}" +
            "\\b(to|into|in|on|onto|as|en|a|al|para|como)( a| an| una| un| la| el| the)? " +
            "(my|mi|mis|your|tu|tus|notes?|notas?|new|nueva)\\b"
    )

    private val KEPT_IT = Regex(
        pattern = "\\b((save|store|clip|and (add|put|write|append|include)) (it|this|that|them|these|those)|" +
            "(clip|recorta|save|guarda|keep) (this |the |esta |la )?(page|pagina|https?://)|" +
            "(guarda|apunta|anota|recorta|agrega|anade|mete)(lo|la|los|las|me|melo|mela|melos|melas)|" +
            "(pon|escribe|incluye)(me)?(lo|la|los|las)|" +
            "(update|actualiza|edit|edita) (my|mi|mis))\\b" +
            // Where an answer is laid out is no place to keep it.
            "(?! (in|into|as|en|como) (a |an |una? )?(tabl[ea]|list|lista|bullets?)\\b)"
    )

    /**
     * Whether the person's own words ask for what the web says to be written: a note, or kept or added somewhere.
     * "Search the web for how to keep basil from flowering" asks only for an answer, the note offered after it.
     */
    fun isWritingAsked(task: String): Boolean {
        val words = PastedText.wordsOf(request = task)
        val folded = TextFolder.fold(text = words)

        return isNoteAsked(task = words) ||
            KEPT_SOMEWHERE.containsMatchIn(input = folded) ||
            KEPT_IT.containsMatchIn(input = folded) ||
            isPageKept(task = task)
    }

    /**
     * Whether a change asks for what the page it writes says: added somewhere, whatever the place is called ("add what
     * https://… says to the garden plan"), or an update with it.
     */
    fun isPageWritten(task: String): Boolean {
        val words = PastedText.wordsOf(request = task).replace(
            regex = ADDRESS,
            replacement = "the page"
        )

        val isPut = PAGE_PUT.containsMatchIn(input = TextFolder.fold(text = words))
        return pagesOf(task = task).isNotEmpty() && (isPut || isWritingAsked(task = task))
    }

    // A labelled word list, accents folded, read only of a change that writes a page's address.
    private val PAGE_PUT = Regex(
        pattern = "\\b(add|append|put|insert|include|write|copy|agreg\\w*|anad\\w*|pon\\w*|met[ea]\\w*|inclu\\w*|" +
            "escrib\\w*|copi\\w*)\\b[^?!\\n]*\\b(to|into|in|on|onto|en|a|al)\\b|" +
            "\\b(update|fill|complete|actualiz\\w*|complet\\w*)\\b[^?!\\n]*\\b(with|from|con|desde|segun)\\b"
    )

    /** Whether [task] asks for a note to be written or added to, not only for an answer. */
    fun isNoteAsked(task: String): Boolean = NOTE_ASKED.containsMatchIn(
        input = task.replace(regex = ADDRESS, replacement = "the page")
    )

    /** The request the web's offer makes of [question], in the words of its button (`chat_web_search_request`). */
    fun offerOf(question: String): String = "${OFFERS.first()}$question"

    /** Whether [task] is the web's offer taken, by its button or by the person's yes. */
    fun isOfferTaken(task: String): Boolean = OFFERS.any { task.startsWith(prefix = it) }

    private val OFFERS = listOf("Search the web: ", "Busca en internet: ")

    // An address's dots would end the sentence the note is asked for in: "add what https://a.org/b says to my note".
    private val ADDRESS = Regex(pattern = "https?://\\S+")

    /**
     * The pages [task] asks for: the addresses in the person's own words, and the sources they ticked, listed alone
     * under it. A file attached is not their words: the shops a CV named were read (the developer, 2026-12-07).
     */
    fun pagesOf(task: String): List<String> {
        // The ticked ones come last, under a blank line: a question of two paragraphs keeps them.
        val below = task
            .substringBefore(delimiter = PastedText.ASKED_BACK)
            .substringAfterLast(delimiter = "\n\n", missingDelimiterValue = "")
            .lines()
            .filter { it.isNotBlank() }

        val ticked = below.takeIf { lines ->
            lines.all { isListed(line = it) }
        }.orEmpty()

        val own = PastedText.wordsOf(request = task)

        val asked = (listOf(own) + ticked).joinToString(separator = "\n")
        return UrlsNamed.writtenIn(text = asked).distinct()
    }

    /**
     * Whether [task]'s own words write a word of [title], a note's name: "add what <address> says to my Lisbon trip
     * note" names "Lisbon trip". The words of a page's address are not the request's.
     */
    fun names(title: String, task: String): Boolean {
        val said = FrameWords.of(text = task.replace(regex = ADDRESS, replacement = " "))

        return FrameWords.of(text = title).any { own ->
            said.any { FrameWords.isSame(one = it, other = own) }
        }
    }

    /**
     * Whether [task] asks for a note and writes one page in its own words: "save <address> as a note". The pages
     * listed alone under a request are not its words: the person ticked them among the sources a search found.
     */
    fun isPageKept(task: String): Boolean {
        val words = PastedText.wordsOf(request = task)

        val own = words
            .lines()
            .filterNot { isListed(line = it) }
            .flatMap { UrlsNamed.writtenIn(text = it) }

        return own.size == 1 && isNoteAsked(task = words)
    }

    // A line that is an address and nothing else.
    private fun isListed(line: String): Boolean =
        UrlsNamed.writtenIn(text = line).singleOrNull() == line.trim()
}
