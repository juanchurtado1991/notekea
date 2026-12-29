package app.notekea.chat.domain.tools

import app.notekea.chat.domain.sources.FoundSource
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.domain.WebSearchProblem
import kotlin.random.Random

/**
 * What a turn found on the web: the pages it may read ([readable]) and, when Settings says to ask first ([asksFirst]),
 * the sources waiting for the person ([found]).
 */
class TurnWeb(val asksFirst: Boolean = false) {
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

    /** The pages whose start the model was given; of the others it has seen nothing yet. */
    val shown = mutableSetOf<String>()

    /** Names this turn's pages in the passage index, apart from any other turn's. */
    val id: String = Random.nextLong().toString()

    /** The pages kept in that index, by the name each has there. */
    val indexed = mutableMapOf<RelativePath, ReadPage>()

    private val failures = mutableListOf<WebSearchProblem>()

    /** Why the turn's searches gave no page at all, as the last one failed; null when one did, or none was made. */
    val problem: WebSearchProblem? get() = failures.lastOrNull().takeIf { waiting.isEmpty() }

    private val unread = mutableMapOf<String, PageProblem>()

    /**
     * Why the turn cannot go on, told by the app and not left to the model: a page needed a browser and this computer
     * has none, or none of the pages the person [ticked] could be read; null while it can.
     */
    fun endOf(ticked: List<String>): PageProblem? {
        if (PageProblem.NO_BROWSER in unread.values) return PageProblem.NO_BROWSER
        val reasons = ticked.map { unread[it] }
        return reasons.firstOrNull().takeIf { null !in reasons }
    }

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

    fun failed(problem: WebSearchProblem) {
        failures += problem
    }

    fun unread(url: String, problem: PageProblem) {
        unread[url] = problem
    }

    fun read(url: String) {
        pages += url
    }

    /** Whether the turn tried to read [url] already. */
    fun hasRead(url: String): Boolean = url in pages

    fun keep(page: ReadPage) {
        texts += page
        unread -= page.address
    }

    fun allow(url: String) {
        readableUrls += url
    }

    private companion object {
        const val MOST_SEARCHES = 3
        const val MOST_PAGES = 8
    }
}
