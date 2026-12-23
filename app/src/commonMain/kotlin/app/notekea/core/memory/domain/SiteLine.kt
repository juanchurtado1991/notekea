package app.notekea.core.memory.domain

import app.notekea.core.domain.markdown.WebAddress

/** How a line of the memory's *Sources* says what the person thinks of a site: "Trusted: fao.org, *.edu". */
object SiteLine {
    // Letters of any script, for a site written in its own ("café.com").
    private val SITE = Regex("(?:\\*|[\\p{L}\\p{N}-]+)${WebAddress.INNER_HOST_PARTS}\\.\\p{L}[\\p{L}\\p{N}-]+")
    private const val SEPARATOR = ","
    private const val TRUSTED = "Trusted:"
    private const val NOT_TRUSTED = "Not trusted:"

    fun of(site: String, isTrusted: Boolean): String = "${labelOf(isTrusted)} $site"

    /** The sites [line] lists after the label, each without the words after it; none when it opens otherwise. */
    fun sitesOf(line: String, isTrusted: Boolean): List<String> {
        val label = labelOf(isTrusted)
        if (!line.startsWith(label, true)) return emptyList()

        return line
            .drop(label.length)
            .split(SEPARATOR)
            .mapNotNull { namedIn(it.trim().substringBefore(' ')).firstOrNull() }
    }

    /** Whether [line] says of a site that it is trusted or not, as the app writes it. */
    fun isJudging(line: String): Boolean = (sitesOf(line, true) + sitesOf(line, false)).isNotEmpty()

    /**
     * [line] without [site], null when nothing is left of it. One in other words is kept whole while it names another
     * site: what it says of each is not known.
     */
    fun without(line: String, site: String): String? {
        val sites = namedIn(line)

        if (sites.none { it.equals(site, true) }) return line
        if (sites.all { it.equals(site, true) }) return null

        val label = listOf(TRUSTED, NOT_TRUSTED).firstOrNull { line.startsWith(it, true) } ?: return line

        val kept = line.drop(label.length).split(SEPARATOR).filterNot {
            namedIn(it).firstOrNull().equals(site, true)
        }

        return line.take(label.length) + kept.joinToString(SEPARATOR)
    }

    /** Every site [text] names, in whatever words. */
    fun namedIn(text: String): List<String> = SITE
        .findAll(input = text)
        .map { it.value }
        .toList()

    private fun labelOf(isTrusted: Boolean): String = if (isTrusted) TRUSTED else NOT_TRUSTED
}
