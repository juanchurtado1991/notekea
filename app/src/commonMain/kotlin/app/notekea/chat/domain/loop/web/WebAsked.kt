package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.loop.frame.FrameWords
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.plan.UrlsNamed
import app.notekea.chat.domain.plan.WritingAsked

/**
 * What a request asks of the web by what it writes (`docs/agent-web.md`): the pages whose address it writes, and
 * whether it asks for a note, so a note written from the web is not left as an answer.
 */
internal object WebAsked {
    /**
     * Whether a change asks for what the page it writes says: added somewhere, whatever the place is called ("add what
     * https://… says to the garden plan"), or an update with it.
     */
    fun isPageWritten(task: String): Boolean =
        pagesOf(task = task).isNotEmpty() && WritingAsked.isPlacedIn(task = task)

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

        return own.size == 1 && WritingAsked.isNoteIn(task = words)
    }

    // A line that is an address and nothing else.
    private fun isListed(line: String): Boolean =
        UrlsNamed.writtenIn(text = line).singleOrNull() == line.trim()
}
