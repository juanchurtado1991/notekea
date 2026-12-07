package app.notekea.chat.domain.tool

import app.notekea.chat.domain.plan.ReadPage
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.FoundSource
import app.notekea.core.web.domain.SourceTrust
import kotlin.random.Random

/**
 * What a turn found on the web (`docs/agent-web.md`, #144): the pages it may read ([readable], of trusted sites or
 * approved by the person) and the sources waiting for the person to approve ([found]).
 */
class TurnWeb {
    private val readableUrls = mutableSetOf<String>()
    private val waiting = mutableListOf<FoundSource>()

    val readable: Set<String> get() = readableUrls.toSet()

    /** Every source found that is not left out as not trusted: the trusted ones and the new ones. */
    val found: List<FoundSource> get() = waiting.filter {
        it.trust != SourceTrust.Trust.NOT_TRUSTED
    }

    /**
     * Whether new sources wait for the person before they are read: Settings → Chat memory, "Ask before reading web
     * pages", off by default; asked for the web in words, the person is not asked again (the developer, 2026-12-07).
     */
    var asksFirst: Boolean = false

    /** Whether a source waits for the person: one found that is neither trusted, left out nor allowed. */
    val isWaiting: Boolean get() = waiting.any {
        it.trust == SourceTrust.Trust.NEW && it.result.url !in readableUrls
    }

    /** How many sources were left out as not trusted, said under the list. */
    val omitted: Int get() = waiting.count { it.trust == SourceTrust.Trust.NOT_TRUSTED }

    // The searches and the pages read this turn: three and eight at most (#144).
    private val searches = mutableListOf<String>()
    private val pages = mutableListOf<String>()
    private val texts = mutableListOf<ReadPage>()

    /** The pages read this turn with the text read: a note write_note writes may be written from them. */
    val pagesRead: List<ReadPage> get() = texts.toList()

    /** The pages whose start the model was given: of the others it has seen nothing yet (`PagePassages`). */
    val shown = mutableSetOf<String>()

    /** What names this turn's pages in the index of passages, apart from any other turn's (`PagePassages`). */
    val id: String = Random.nextLong().toString()

    /** The pages kept in that index, by the name each has there. */
    val indexed = mutableMapOf<RelativePath, ReadPage>()

    // What is done when the turn ends: what it kept beside itself is let go.
    private val closing = mutableListOf<suspend () -> Unit>()

    /** [close] runs when the turn ends. */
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
    }
}
