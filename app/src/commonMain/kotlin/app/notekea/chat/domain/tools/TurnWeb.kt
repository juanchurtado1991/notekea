package app.notekea.chat.domain.tools

import app.notekea.chat.domain.sources.FoundSource
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.chat.domain.writing.SourceMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.RelativePath
import kotlin.random.Random

/**
 * What a turn found on the web: the pages it may read ([readable]) and, when Settings says to ask first ([asksFirst]),
 * the sources waiting for the person ([found]). The pages it may cite, those the chat's [lastAnswer] links and then
 * each one read, are numbered: the model writes the number and the code its link ([linked]).
 */
class TurnWeb(val asksFirst: Boolean = false, lastAnswer: String? = null) {
    private val readableUrls = mutableSetOf<String>()
    private val waiting = mutableListOf<FoundSource>()

    val readable: Set<String> get() = readableUrls.toSet()

    /** Every source found that is not left out as not trusted. */
    val found: List<FoundSource> get() = waiting.filter {
        it.trust != SourceTrust.Trust.NOT_TRUSTED
    }

    /** Whether a source waits for the person: one found that is neither left out nor allowed. */
    val isWaiting: Boolean get() = found.any { it.result.url !in readableUrls }

    /** How many sources were left out as not trusted, said under the list. */
    val omitted: Int get() = waiting.count { it.trust == SourceTrust.Trust.NOT_TRUSTED }

    // The searches and the pages read this turn: three and eight at most.
    private val searches = mutableListOf<String>()
    private val pages = mutableListOf<String>()
    private val texts = mutableListOf<ReadPage>()

    /** The pages read this turn with the text read: a note write_note writes may be written from them. */
    val pagesRead: List<ReadPage> get() = texts.toList()

    private val answered = MarkdownPatterns.WEB_LINK
        .findAll(lastAnswer.orEmpty())
        .map { ReadPage(it.groupValues[MarkdownPatterns.WEB_ADDRESS_GROUP], "") }
        .toList()

    // The nth is cited as `[@n]`: a page keeps its number however many are read after it.
    private val cited: List<ReadPage> get() = (answered + texts).distinctBy { it.address }

    /** The mark the page read at [address] is cited by, `[@2]`, told where its text is given. */
    fun markOf(address: String): String = SourceMarks.of(cited.indexOfFirst { it.address == address } + 1)

    /** Every page a text may cite, the last answer's too, each with its number. */
    val citable: List<String> get() = numbersOf { true }

    /**
     * [text] of the model's with each page's mark ([SourceMarks]) made its link, a mark of no page dropped; one the
     * [line] of the note it is written from has already stays as it is.
     */
    fun linked(text: String, line: String = ""): String {
        val pages = cited
        return SourceMarks.linked(text, SourceMarks.numbersIn(line).toSet()) { pages.getOrNull(it - 1)?.link }
    }

    private val told = mutableSetOf<String>()

    /** The pages an address may lead to ([ReadPage.pageOf]): those the turn was given ([see]) and those it may cite. */
    val seen: Set<String> get() = told + cited.map { ReadPage.pageOf(it.address) }

    /** Keeps the addresses of [text], given to the model; those of the [call] it answers are the model's own. */
    fun see(text: String, call: String = "") {
        told += ReadPage.pagesIn(text) - ReadPage.pagesIn(call)
    }

    /** Whether [text] says which page it is from: by its mark, or by an address the turn has [seen]. */
    fun isCited(text: String): Boolean {
        val pages = seen
        val isLinked = ReadPage.pagesIn(text).any { it in pages }
        return isLinked || SourceMarks.numbersIn(text).any { it in 1..cited.size }
    }

    /** The chat's last [answer] as the model reads it: each link by its page's mark, the pages listed under it. */
    fun withNumbers(answer: String): String {
        if (answered.isEmpty()) return answer

        val text = MarkdownPatterns.WEB_LINK.replace(answer) { link ->
            val page = ReadPage(link.groupValues[MarkdownPatterns.WEB_ADDRESS_GROUP], "")
            val mark = SourceMarks.of(cited.indexOf(page) + 1)
            val words = link.groupValues[WORDS_GROUP]
            if (words == page.host) mark else "$words $mark"
        }

        val pages = numbersOf { it in answered }
        return "$text\n$PAGES_LINKED ${pages.joinToString()}"
    }

    private fun numbersOf(isListed: (ReadPage) -> Boolean): List<String> = cited
        .mapIndexed { index, page -> page to "${SourceMarks.of(index + 1)} ${page.address}" }
        .filter { (page, _) -> isListed(page) }
        .map { (_, line) -> line }

    /** The pages whose start the model was given; of the others it has seen nothing yet. */
    val shown = mutableSetOf<String>()

    /** Names this turn's pages in the passage index, apart from any other turn's. */
    val id: String = Random.nextLong().toString()

    /** The pages kept in that index, by the name each has there. */
    val indexed = mutableMapOf<RelativePath, ReadPage>()

    // What is done when the turn ends: what it kept beside itself is let go.
    private val closing = mutableListOf<suspend () -> Unit>()

    fun onEnd(close: suspend () -> Unit) {
        closing += close
    }

    /** The turn ended: everything kept for it alone is let go. */
    suspend fun end() {
        closing.forEach { it() }
        closing.clear()
    }

    val canSearch: Boolean get() = searches.size < MOST_SEARCHES
    val canRead: Boolean get() = pages.size < MOST_PAGES

    fun add(sources: List<FoundSource>) {
        waiting += sources
    }

    fun searched(query: String) {
        searches += query
    }

    fun read(url: String) {
        pages += url
    }

    /** Whether the turn tried to read [url] already. */
    fun hasRead(url: String): Boolean = url in pages

    fun keep(page: ReadPage) {
        texts += page
    }

    fun allow(url: String) {
        readableUrls += url
    }

    private companion object {
        const val MOST_SEARCHES = 3
        const val MOST_PAGES = 8
        const val WORDS_GROUP = 1
        const val PAGES_LINKED = "Pages it links:"
    }
}
