package app.notekea.chat.domain.writing

import app.notekea.chat.domain.frame.FrameWords
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownCode
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.TableRow
import app.notekea.core.domain.markdown.WebAddress
import app.notekea.core.notes.domain.index.TokenEstimate
import app.notekea.core.web.domain.WebHost

/**
 * The web links of what the chat writes, each held to where the turn has been: a page [opened] (read now, or linked by
 * an earlier answer), an address of the person's [own] texts, or one only [seen] in a search's results or in a page.
 * [told] is what else the turn was given: its words are known, never its addresses, which may be the model's.
 */
class WebLinks(
    opened: List<ReadPage> = emptyList(),
    private val own: List<String> = emptyList(),
    private val seen: List<String> = emptyList(),
    private val told: List<String> = emptyList()
) {
    private val pages = opened.distinctBy { it.address }
    private val openedUrls = pages.map { it.address }.toSet()
    private val owned by lazy { own.flatMap { addressesIn(it) }.toSet() }

    // The pages each page links.
    private val held by lazy {
        pages.associateWith { page -> addressesIn(page.text).mapTo(HashSet(), ReadPage::keyOf) }
    }

    // Every address known, by the page it names; the person's own way to write it first, then the page opened.
    private val known by lazy {
        (owned + openedUrls + (seen + pages.map { it.text }).flatMap { addressesIn(it) }).groupBy(ReadPage::keyOf)
    }

    private val sites by lazy { known.values.mapTo(HashSet()) { WebHost.of(it.first()) } }
    private val read by lazy { PageCited.readOf(pages) }
    private val texts = own + seen + told + pages.map { it.text }
    private val words by lazy { texts.flatMapTo(HashSet()) { FrameWords.of(it) } }

    /** These, with the [pages] and the texts of the person's a change is made from. */
    fun knowing(pages: List<ReadPage>, own: List<String>): WebLinks =
        WebLinks(this.pages + pages, this.own + own, seen, told)

    /**
     * [text] with no link to an address the turn does not know: it is set to the one page opened on its site, or taken
     * out. Nor one only seen that is cited as a source: it is set to the page that says its line, or else to the one
     * that holds it. A line that loses its link is cited by what it says ([PageCited]). The person's own links, and
     * code, stay as they are.
     */
    fun kept(text: String): String {
        if (WEB !in text) return text
        val fences = FenceTracker()

        val lines = text.split('\n').mapNotNull { line ->
            val isLeft = fences.read(line) || WEB !in line
            if (isLeft) line else keptIn(line)
        }

        val joined = lines.joinToString("\n")

        return when {
            DROPPED !in joined -> joined
            WEB !in joined -> PageCited.of(joined.replace(DROPPED, ""), pages)
            else -> lines.joinToString("\n") { if (DROPPED in it) citedIn(it.replace(DROPPED, "")) else it }
        }
    }

    private fun citedIn(line: String): String = if (WEB in line) line else PageCited.citedOf(line, read)

    // [line] with its links checked, [DROPPED] at its end when it lost one; null when it was that link alone.
    private fun keptIn(line: String): String? {
        // "[https://…]", an address in brackets alone, is made the link it stands for, and a page's link wrapped as a
        // note's, "[[site](address)]", is the page's link alone.
        val linked = changedIn(line, ALONE) { found ->
            val address = found.groupValues[1]
            if (address in owned) found.value else linkOf(WebHost.of(address), address)
        }

        // One between "<" and ">" that will not stay leaves none of them behind.
        val opened = changedIn(linked, WebAddress.BRACKETED) { found ->
            if (knownAs(found.groupValues[1]) == null) found.groupValues[1] else found.value
        }

        val unwrapped = changedIn(opened, WRAPPED) { found ->
            if (found.groupValues[WRAPPED_ADDRESS] in owned) found.value else found.groupValues[1]
        }

        val sources = mutableListOf<ReadPage>()
        val checked = changedIn(unwrapped, LINK) { checkedOf(it, unwrapped, sources) }

        val left = checked
            .replace(LEFT_OPEN, DROPPED)
            .replace(BEFORE_STOP, "$1")
            .replace(DROPPED, "")

        val isLost = DROPPED in checked
        val marks = LineMarks.of(left)
        val isEmpty =
            isLost && !marks.isTableRow && !hasWords(marks.text)
        if (isEmpty) return null

        val source = sources.firstOrNull()?.takeUnless { WEB in left || PageCited.isFrame(left) }
        val cited = source?.let { PageCited.citing(left, it) } ?: left
        return if (isLost) cited + DROPPED else cited
    }

    private fun changedIn(line: String, regex: Regex, change: (MatchResult) -> String): String {
        val code = MarkdownCode.inlineRangesOf(line)
        return regex.replace(line) { if (MarkdownCode.isWithin(it.range, code)) it.value else change(it) }
    }

    // [found], a link or an address written alone in [line], as it may stand.
    private fun checkedOf(found: MatchResult, line: String, sources: MutableList<ReadPage>): String {
        val before = found.groupValues[BEFORE]
        val raw = found.groupValues[RAW]

        if (raw.isNotEmpty()) {
            val written = raw.take(endOf(raw))
            val address = knownAs(written) ?: openedOn(written)
            return (address?.let { before + it } ?: DROPPED) + raw.drop(written.length)
        }

        val written = MarkdownPatterns.destinationOf(found.groupValues[WHERE])
        if (!written.startsWith(HTTP) || WEB !in written) return found.value

        val label = found.groupValues[WORDS]
        val next = line.substring(found.range.last + 1).firstOrNull { it.isLetterOrDigit() || it in STOPS }
        val named = knownAs(written)
        val isSource = named != null && isSource(found, line, named)
        val source = if (isSource) sourceOf(line, named.orEmpty()) else null

        // A site named within a sentence is a word of it: it stays, and the page is cited after the line.
        if (source != null && next != null && next !in ENDS) {
            sources += source
            return before + label
        }

        val address = if (isSource) source?.address else named ?: openedOn(written)

        if (address == null) {
            val isWordless = isNoise(label, written, next)
            return if (isWordless) DROPPED else before + label + DROPPED
        }

        val honest = if (address in openedUrls && address !in owned) labelOf(label, written, address) else label
        val isAsWritten = address == written && honest == label
        return if (isAsWritten) found.value else before + found.groupValues[EMBED] + linkOf(honest, address)
    }

    // [address] as the turn knows it: the same page, or else the only one known that is the same but for its query.
    private fun knownAs(address: String): String? {
        val key = ReadPage.keyOf(address)
        val same = known[key]
        if (same != null) return same.firstOrNull { it == address } ?: same.first()

        return known.entries
            .singleOrNull { (other, _) -> withoutQuery(other) == withoutQuery(key) }
            ?.value
            ?.first()
    }

    private fun withoutQuery(key: String): String = key.substringBefore('?').trimEnd('/')

    private fun openedOn(address: String): String? = pages.singleOrNull { it.host == WebHost.of(address) }?.address

    // Whether a link to an address only seen stands as the source of what is said beside it: named by its site or its
    // address, as sources are cited, and not alone in its line, item or cell, as a link that was asked for is.
    private fun isSource(found: MatchResult, line: String, address: String): Boolean {
        val isOnlySeen = address !in owned && address !in openedUrls
        val isLink = found.groupValues[EMBED].isEmpty()
        val isNamed = isSite(found.groupValues[WORDS], address)
        if (!isOnlySeen || !isLink || !isNamed) return false

        val cell = TableRow.cellRanges(line, false)?.firstOrNull { found.range.first in it }
        val beside = cell?.let(line::substring) ?: LineMarks.of(line).text
        return hasWords(LINK.replace(beside, ""))
    }

    // The page that says [line], as [PageCited] reads it, or else the only one that links [address].
    private fun sourceOf(line: String, address: String): ReadPage? = PageCited.backingOf(LINK.replace(line, " "), read)
        ?: pages.singleOrNull { ReadPage.keyOf(address) in held.getValue(it) }

    // Whether [label] is a web address, or the name of a site: that of [address], or another the turn knows. A folder
    // taken for one ("https://Recipes/Pasta e fagioli") has no dot.
    private fun isSite(label: String, address: String): Boolean {
        val site = WebHost.of(nameOf(label))
        val isKnown = site == WebHost.of(address) || site in sites
        return WEB in label || ('.' in site && isKnown)
    }

    // A label that names another address than the one it leads to takes the site of that one.
    private fun labelOf(label: String, written: String, address: String): String {
        val isHonest = !isSite(label, written) || nameOf(label).lowercase() in address.lowercase()
        return if (isHonest) label else WebHost.of(address)
    }

    private fun nameOf(label: String): String = label.trim { !it.isLetterOrDigit() }

    // Whether the words of a link taken out go with it: a tool's call written out; or, with no word of the sentence
    // [next], the site it cited or words the turn never saw ("site", "aquí").
    private fun isNoise(label: String, address: String, next: Char?): Boolean {
        val isLast = next?.isLetterOrDigit() != true
        return TRACE.containsMatchIn(label.trim()) || (isLast && (isSite(label, address) || !isSeen(label)))
    }

    // A script with no spaces has no words to compare: its label is looked for whole.
    private fun isSeen(label: String): Boolean = FrameWords.of(label).any { it in words } ||
        (label.any(TokenEstimate::isUnspaced) && texts.any { label.trim() in it })

    // Where an address written alone in a text ends: with one the turn knows, when no letter of an address follows it;
    // else before the first sign or letter of a script that writes no spaces ("https://a.jp/xです").
    private fun endOf(raw: String): Int {
        val whole = known.values
            .flatten()
            .filter { raw.startsWith(it) }
            .maxOfOrNull { it.length }

        val isWhole = whole != null && raw.getOrNull(whole)?.let { it > LAST_ASCII } != false
        return if (isWhole) whole else cutOf(raw)
    }

    private fun linkOf(label: String, address: String): String = "[$label]($address)"

    companion object {
        private const val HTTP = "http"
        private const val WEB = "://"
        private const val LAST_ASCII = '\u007F'

        // What may follow a source cited at the end of a sentence, a cell or its own brackets.
        private const val ENDS = ".!?…;)]|。！？；）」』】"

        // Those, and what only parts a sentence.
        private const val STOPS = "$ENDS,:，、："

        // A link or an address alone, and the spaces before it. A link's address may hold spaces: a note's path
        // written as one has them ("https://Recipes/Pasta e fagioli").
        private const val BEFORE = 1
        private const val EMBED = 2
        private const val WORDS = 3
        private const val WHERE = 4
        private const val RAW = 5
        private val LINK = Regex("([ \\t]*)(?:${MarkdownPatterns.MARKDOWN_LINK.pattern}|(${WebAddress.BARE.pattern}))")

        private val ALONE = Regex("\\[(https?://[^\\]\\s]+)](?!\\()")

        // Group 1: the link; then its own groups.
        private const val WRAPPED_ADDRESS = 1 + MarkdownPatterns.WEB_ADDRESS_GROUP
        private val WRAPPED = Regex("\\[(${MarkdownPatterns.WEB_LINK.pattern})]")

        // Where a link was dropped, so that only what it left behind goes: a task's box and a call's brackets stay.
        private const val DROPPED = "\uE000"

        // "()" and "[]" a dropped link left behind, and the space between it and a full stop.
        private val LEFT_OPEN = Regex("[ \\t]*(\\(\\s*$DROPPED\\s*\\)|\\[\\s*$DROPPED\\s*])")
        private val BEFORE_STOP = Regex("[ \\t]*$DROPPED[ \\t]*([.,;:])")

        // A tool's call as the loop writes its result's heading: the tool, then in quotes what it was called with.
        private val TRACE = Regex("^\\p{Ll}[\\p{Ll}_]* \"")

        /** The web addresses [text] writes, in links or alone; one alone both whole and as far as its script says. */
        fun addressesIn(text: String): List<String> = LINK
            .findAll(text)
            .flatMap {
                val raw = it.groupValues[RAW]
                val written = MarkdownPatterns.destinationOf(it.groupValues[WHERE])
                if (raw.isEmpty()) listOf(written) else listOf(raw, raw.take(cutOf(raw)))
            }.filter { it.startsWith(HTTP) && hasWords(WebHost.of(it)) }
            .toList()

        private fun cutOf(raw: String): Int = raw
            .indexOfFirst { it > LAST_ASCII && (TokenEstimate.isUnspaced(it) || !it.isLetterOrDigit()) }
            .let { if (it < 0) raw.length else it }

        private fun hasWords(text: String): Boolean = text.any { it.isLetterOrDigit() }
    }
}
