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

    private val sourceKeys by lazy { sources.mapTo(HashSet()) { ReadPage.keyOf(it).lowercase() } }

    // Every address known, by the page it names, whatever its case.
    private val known by lazy {
        (sources + pages.flatMap { addressesIn(it.text) }).groupBy { ReadPage.keyOf(it).lowercase() }
    }

    private val read by lazy { PageCited.readOf(pages) }

    /** These, with the [pages] and the texts of the person's a change is made from. */
    fun knowing(pages: List<ReadPage>, own: List<String>): WebLinks =
        WebLinks(this.pages + pages, this.own + own, results)

    /**
     * [text] with each link whose address the turn knows as it is, but for one cited as a source of a line an opened
     * page tells, and only seen inside a page: it leads to that page. A link to an address it does not know leads to
     * the one page opened on the site it names, or is its words alone. Code stays as written.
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
        val isCited = isSite(label, written)
        val address = knownAs(written)

        if (address != null) {
            val isOnlySeen = ReadPage.keyOf(address).lowercase() !in sourceKeys
            val source = if (isCited && isOnlySeen) PageCited.backingOf(LINK.replace(line, " "), read) else null
            return source?.let(::linkTo) ?: found.value.replace(written, address)
        }

        val page = if (isCited) openedOn(written) else null
        return page?.let(::linkTo) ?: if (WEB in label) WebHost.of(written) else label
    }

    // [raw], an address alone, [written] between "<" and ">" or not: its own label.
    private fun addressOf(written: String, raw: String): String {
        // The longest that is known, else as far as its script says: "https://a.jp/xです".
        val cut = cutOf(raw)
        val whole = (raw.length downTo cut).map(raw::take).firstOrNull { knownAs(it) != null }
        val address = whole ?: raw.take(cut)
        val known = whole?.let(::knownAs)
        if (known != null) return written.replace(address, known)
        return (openedOn(address)?.address ?: WebHost.of(address)) + raw.drop(address.length)
    }

    // [address] as it is when the turn knows it, or as the turn has it when only its case is another; null when not.
    private fun knownAs(address: String): String? {
        val key = ReadPage.keyOf(address)
        val same = known[key.lowercase()] ?: return null
        return if (same.any { ReadPage.keyOf(it) == key }) address else same.first()
    }

    private fun openedOn(address: String): ReadPage? = pages.singleOrNull { it.host == WebHost.of(address) }

    // Whether [label] cites [address] as a source: its site, an address, or the word the prompts show.
    private fun isSite(label: String, address: String): Boolean {
        val name = label.trim { !it.isLetterOrDigit() }
        val isHost = name.none { it.isWhitespace() } && WebHost.of(name) == WebHost.of(address)
        return isHost || WEB in name || name == AnswerLinks.LABEL
    }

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
            .flatMap {
                val raw = rawOf(it)
                val written = MarkdownPatterns.destinationOf(it.groupValues[WHERE])
                if (raw.isEmpty()) listOf(written) else listOf(raw, raw.take(cutOf(raw)))
            }.filter { address -> address.startsWith(HTTP) && WebHost.of(address).any { it.isLetterOrDigit() } }
            .toList()

        private fun rawOf(found: MatchResult): String = found.groupValues[BRACKETED] + found.groupValues[BARE]

        // Where an address alone ends: before the first sign, or letter of a script that writes no spaces.
        private fun cutOf(raw: String): Int = raw
            .indexOfFirst { it > LAST_ASCII && (TokenEstimate.isUnspaced(it) || !it.isLetterOrDigit()) }
            .let { if (it < 0) raw.length else it }
    }
}
