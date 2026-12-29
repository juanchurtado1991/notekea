package app.notekea.chat.domain.writing

import app.notekea.chat.domain.prompt.AnswerLinks
import app.notekea.core.domain.markdown.MarkdownCode
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.WebAddress
import app.notekea.core.notes.domain.index.TokenEstimate
import app.notekea.core.web.domain.WebHost

/**
 * The web links of what the chat writes, each held to the addresses the turn knows: of the pages [opened] (read now, or
 * linked by an earlier answer), in the person's [own] texts, in a search's [results], or seen inside a page.
 */
class WebLinks(
    opened: List<ReadPage> = emptyList(),
    private val own: List<String> = emptyList(),
    private val results: List<String> = emptyList()
) {
    private val pages = opened.distinctBy { it.address }

    // What may stand as a source. The person writes a site bare too: "cp.pt".
    private val sources by lazy {
        val bare = own.map { text -> PageSources.SITE.replace(text) { "https://${it.value}" } }
        (own + bare + results).flatMap { addressesIn(it) } + pages.map { it.address }
    }

    private val sourceKeys by lazy { sources.mapTo(HashSet(), ReadPage::keyOf) }

    // Every address known, by the page it names.
    private val known by lazy { sourceKeys + pages.flatMap { addressesIn(it.text) }.map(ReadPage::keyOf) }

    private val read by lazy { PageCited.readOf(pages) }

    /** These, with the [pages] and the texts of the person's a change is made from. */
    fun knowing(pages: List<ReadPage>, own: List<String>): WebLinks =
        WebLinks(this.pages + pages, this.own + own, results)

    /**
     * [text] with each link whose address the turn knows as it is, but for one cited as a source of a line an opened
     * page tells, and only seen elsewhere inside a page: it leads to that page. A link to an address it does not know
     * leads to the one page opened on its site when it names the site alone, or to the one that tells its line when its
     * word is the one the prompts show, else it is its words. Code stays as written.
     */
    fun kept(text: String): String {
        if (WEB !in text) return text
        val code = MarkdownCode.linesOf(text)

        return text.split('\n').withIndex().joinToString("\n") { (index, line) ->
            if (WEB !in line || index in code) line else keptIn(line)
        }
    }

    private fun keptIn(line: String): String {
        // "[https://…]", an address in brackets alone, is made the link it stands for, and a page's link wrapped as a
        // note's, "[[site](address)]", is the page's link alone.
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

    // The page opened that says [line]; none when one says it right beside its link to [address], as that may be what
    // the line tells of: "The official site is [parks.org](…)".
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

    // [raw], an address alone, [written] between "<" and ">" or not: its own label.
    private fun addressOf(written: String, raw: String): String {
        // The longest that is known, else as far as its script says: "https://a.jp/xです".
        val cut = cutOf(raw)
        if ((raw.length downTo cut).any { isKnown(raw.take(it)) }) return written
        val address = raw.take(cut)
        return (sitePage(address, address)?.address ?: WebHost.withPort(address)) + raw.drop(cut)
    }

    private fun isKnown(address: String): Boolean = ReadPage.keyOf(address) in known

    // The one page opened on the site of [address], when [label] is that site alone, or the word the prompts show.
    private fun sitePage(label: String, address: String): ReadPage? {
        val host = WebHost.of(address)
        val name = nameOf(label)
        val isSite = name.none { it.isWhitespace() } && ReadPage.keyOf(name) == host
        return if (isSite || isShown(label)) pages.singleOrNull { it.host == host } else null
    }

    // Whether [label] cites [address] as a source: by its site, an address on it, or the word the prompts show.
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

        // A link, or an address alone, between "<" and ">" or not. A link's address may hold spaces: a note's path
        // written as one has them ("https://Recipes/Pasta e fagioli").
        private const val WORDS = 2
        private const val WHERE = 3
        private const val BRACKETED = 4
        private const val BARE = 5

        private val LINK = Regex(
            "${MarkdownPatterns.MARKDOWN_LINK.pattern}|${WebAddress.BRACKETED.pattern}|(${WebAddress.BARE.pattern})"
        )

        private val ALONE = Regex("\\[(https?://[^\\]\\s]+)](?!\\()")

        // Group 1: the link; then its own groups.
        private const val WRAPPED_ADDRESS = 1 + MarkdownPatterns.WEB_ADDRESS_GROUP
        private val WRAPPED = Regex("\\[(${MarkdownPatterns.WEB_LINK.pattern})]")

        /** The web addresses [text] writes, in links or alone; one alone both whole and as far as its script says. */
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

        // Where an address alone ends: before the first sign, or letter of a script that writes no spaces.
        private fun cutOf(raw: String): Int = raw
            .indexOfFirst { it > LAST_ASCII && (TokenEstimate.isUnspaced(it) || !it.isLetterOrDigit()) }
            .let { if (it < 0) raw.length else it }
    }
}
