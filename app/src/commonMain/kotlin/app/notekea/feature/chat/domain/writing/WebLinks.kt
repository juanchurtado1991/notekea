package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.MarkdownCode
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.WebAddress
import app.notekea.core.notes.domain.index.TokenEstimate
import app.notekea.core.web.domain.WebHost
import app.notekea.feature.chat.domain.prompt.AnswerLinks

class WebLinks(
    opened: List<ReadPage> = emptyList(),
    private val own: List<String> = emptyList(),
    private val results: List<String> = emptyList()
) {
    private val pages = opened.distinctBy { it.address }

    private val sources by lazy {
        val bare = own.map { text -> PageSources.SITE.replace(text) { "https://${it.value}" } }
        (own + bare + results).flatMap { addressesIn(it) } + pages.map { it.address }
    }

    private val sourceKeys by lazy { sources.mapTo(HashSet(), ReadPage::keyOf) }

    private val known by lazy { sourceKeys + pages.flatMap { addressesIn(it.text) }.map(ReadPage::keyOf) }

    private val read by lazy { PageCited.readOf(pages) }

    fun knowing(pages: List<ReadPage>, own: List<String>): WebLinks =
        WebLinks(this.pages + pages, this.own + own, results)

    /** An unknown address leads to an opened page of its site, or stays plain words; code is untouched. */
    fun kept(text: String): String {
        if (WEB !in text) return text
        val code = MarkdownCode.linesOf(text)

        return text.split('\n').withIndex().joinToString("\n") { (index, line) ->
            if (WEB !in line || index in code) line else keptIn(line)
        }
    }

    private fun keptIn(line: String): String {
        val linked = changedIn(line, ALONE) { found ->
            val address = found.groupValues[1]
            if (isOwn(address)) found.value else "[${WebHost.of(address)}]($address)"
        }

        val unwrapped = changedIn(linked, WRAPPED) { found ->
            if (isOwn(found.groupValues[WRAPPED_ADDRESS])) found.value else found.groupValues[1]
        }

        return changedIn(unwrapped, LINK) { found ->
            val raw = rawOf(found)
            if (raw.isEmpty()) linkOf(found, unwrapped) else addressOf(found.value, raw)
        }
    }

    private fun isOwn(address: String): Boolean = own.any { address in it }

    private fun changedIn(line: String, regex: Regex, change: (MatchResult) -> String): String {
        val code = MarkdownCode.inlineRangesOf(line)
        return regex.replace(line) { if (MarkdownCode.isWithin(it.range, code)) it.value else change(it) }
    }

    private fun linkOf(found: MatchResult, line: String): String {
        val written = MarkdownPatterns.destinationOf(found.groupValues[WHERE])
        if (!written.startsWith(HTTP) || WEB !in written) return found.value

        val label = found.groupValues[WORDS]

        if (isKnown(written)) {
            val isOnlySeen = ReadPage.keyOf(written) !in sourceKeys
            val source = if (isOnlySeen && isCited(label, written)) sourceOf(line, written) else null
            return source?.let(::linkTo) ?: found.value
        }

        val source = sitePage(label, written) ?: if (isShown(label)) sourceOf(line, written) else null

        return source?.let(::linkTo)
            ?: WebAddress.BARE.replace(label) { addressOf(it.value, it.value) }
    }

    private fun sourceOf(line: String, address: String): ReadPage? {
        val said = LINK.replace(line, " ")
        val key = ReadPage.keyOf(address)

        val beside = pages.flatMap { page ->
            LINK
                .findAll(page.text)
                .filter { link -> addressesOf(link).any { ReadPage.keyOf(it) == key } }
                .map { page to PageCited.windowsAt(page.text, it.range.first) }
        }

        return if (PageCited.backingOf(said, beside) == null) PageCited.backingOf(said, read) else null
    }

    private fun addressOf(written: String, raw: String): String {
        val cut = cutOf(raw)
        if ((raw.length downTo cut).any { isKnown(raw.take(it)) }) return written
        val address = raw.take(cut)
        return (sitePage(address, address)?.address ?: WebHost.withPort(address)) + raw.drop(cut)
    }

    private fun isKnown(address: String): Boolean = ReadPage.keyOf(address) in known

    private fun sitePage(label: String, address: String): ReadPage? {
        val host = WebHost.of(address)
        val name = nameOf(label)
        val isSite = name.none { it.isWhitespace() } && ReadPage.keyOf(name) == host
        return if (isSite || isShown(label)) pages.singleOrNull { it.host == host } else null
    }

    private fun isCited(label: String, address: String): Boolean {
        val name = nameOf(label)
        val isOnSite = name.none { it.isWhitespace() } && WebHost.of(name) == WebHost.of(address)
        return isOnSite || isShown(label)
    }

    private fun isShown(label: String): Boolean = nameOf(label) == AnswerLinks.LABEL

    private fun nameOf(label: String): String = label.trim { !it.isLetterOrDigit() }

    private fun linkTo(page: ReadPage): String = "[${page.host}](${page.address})"

    companion object {
        private const val HTTP = "http"
        private const val WEB = "://"
        private const val LAST_ASCII = '\u007F'

        // A link's address may hold spaces: a note's path written as a web address has them.
        private const val WORDS = 2
        private const val WHERE = 3
        private const val BRACKETED = 4
        private const val BARE = 5

        private val LINK = Regex(
            "${MarkdownPatterns.MARKDOWN_LINK.pattern}|${WebAddress.BRACKETED.pattern}|(${WebAddress.BARE.pattern})"
        )

        private val ALONE = Regex("\\[(https?://[^\\]\\s]+)](?!\\()")

        private const val WRAPPED_ADDRESS = 1 + MarkdownPatterns.WEB_ADDRESS_GROUP
        private val WRAPPED = Regex("\\[(${MarkdownPatterns.WEB_LINK.pattern})]")

        fun addressesIn(text: String): List<String> = LINK
            .findAll(text)
            .flatMap { addressesOf(it) }
            .filter { address -> address.startsWith(HTTP) && WebHost.of(address).any { it.isLetterOrDigit() } }
            .toList()

        private fun addressesOf(link: MatchResult): List<String> {
            val raw = rawOf(link)
            val written = MarkdownPatterns.destinationOf(link.groupValues[WHERE])
            return if (raw.isEmpty()) listOf(written) else listOf(raw, raw.take(cutOf(raw)))
        }

        private fun rawOf(found: MatchResult): String = found.groupValues[BRACKETED] + found.groupValues[BARE]

        private fun cutOf(raw: String): Int = raw
            .indexOfFirst { it > LAST_ASCII && (TokenEstimate.isUnspaced(it) || !it.isLetterOrDigit()) }
            .let { if (it < 0) raw.length else it }
    }
}
