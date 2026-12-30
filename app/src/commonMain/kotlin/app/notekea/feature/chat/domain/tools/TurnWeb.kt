package app.notekea.feature.chat.domain.tools

import app.notekea.core.common.files.RelativePath
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.chat.domain.sources.FoundSource
import app.notekea.feature.chat.domain.sources.SourceTrust
import app.notekea.feature.chat.domain.writing.ReadPage
import kotlin.random.Random

class TurnWeb(val asksFirst: Boolean = false) {
    private val readableUrls = mutableSetOf<String>()
    private val waiting = mutableListOf<FoundSource>()

    val readable: Set<String> get() = readableUrls.toSet()

    val found: List<FoundSource> get() = waiting.filter {
        it.trust != SourceTrust.Trust.NOT_TRUSTED
    }

    val isWaiting: Boolean get() = found.any { it.result.url !in readableUrls }

    val omitted: Int get() = waiting.count { it.trust == SourceTrust.Trust.NOT_TRUSTED }

    private val searches = mutableListOf<String>()
    private val pages = mutableListOf<String>()
    private val texts = mutableListOf<ReadPage>()

    val pagesRead: List<ReadPage> get() = texts.toList()

    val shown = mutableSetOf<String>()

    val id: String = Random.nextLong().toString()

    val indexed = mutableMapOf<RelativePath, ReadPage>()

    private val failures = mutableListOf<WebSearchProblem>()

    /** Null when a search gave a page or none was made. */
    val problem: WebSearchProblem? get() = failures.lastOrNull().takeIf { waiting.isEmpty() }

    private val unread = mutableMapOf<String, PageProblem>()

    fun endOf(ticked: List<String>): PageProblem? {
        if (PageProblem.NO_BROWSER in unread.values) return PageProblem.NO_BROWSER
        val reasons = ticked.map { unread[it] }
        return reasons.firstOrNull().takeIf { null !in reasons }
    }

    private val closing = mutableListOf<suspend () -> Unit>()

    fun onEnd(close: suspend () -> Unit) {
        closing += close
    }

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
