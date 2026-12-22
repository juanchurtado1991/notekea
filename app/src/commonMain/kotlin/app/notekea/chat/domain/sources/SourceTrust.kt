package app.notekea.chat.domain.sources

import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection

/**
 * Whether a page's site is trusted, untrusted or new, by domain: "fao.org" covers its pages and subdomains, "*.edu" a
 * suffix. Of the memory, only the lines the chat writes for a site count ("Trusted: fao.org, *.edu"): one in other
 * words trusts nothing.
 */
class SourceTrust(
    sources: Collection<String>,
    memory: List<MemoryLine>
) {
    private val lines = memory.filter { it.section == MemorySection.SOURCES }.map { it.text }
    private val trusted = sources.map { siteOf(it) } + sitesAfter(TRUSTED)
    private val untrusted = sitesAfter(NOT_TRUSTED)

    fun of(domain: String): Trust {
        val site = siteOf(domain)

        // Only a bare host is judged: one with a query, a path or a user in it ("evil.com?x=.fao.org") could end in a
        // trusted suffix it is not on.
        val isHost = HOST.matches(site)

        return when {
            !isHost -> Trust.NEW

            untrusted.any {
                covers(it, site)
            } -> Trust.NOT_TRUSTED

            trusted.any {
                covers(it, site)
            } -> Trust.TRUSTED

            else -> Trust.NEW
        }
    }

    private fun covers(
        pattern: String,
        site: String
    ): Boolean = if (pattern.startsWith("*.")) {
        site.endsWith(pattern.drop(1))
    } else {
        site == pattern || site.endsWith(".$pattern")
    }

    // The sites the lines opening with [label] list, each without the words written after it.
    private fun sitesAfter(label: String): List<String> = lines
        .filter { it.startsWith(label, true) }
        .flatMap { it.drop(label.length).split(',') }
        .map { siteOf(it.trim().substringBefore(' ')) }

    private fun siteOf(domain: String): String = domain.lowercase().removePrefix(WWW)

    enum class Trust { TRUSTED, NOT_TRUSTED, NEW }

    private companion object {
        const val TRUSTED = "Trusted:"
        const val NOT_TRUSTED = "Not trusted:"
        const val WWW = "www."

        // Letters of any script, for a site written in its own ("café.com").
        val HOST = Regex("[\\p{L}\\p{N}-]+(\\.[\\p{L}\\p{N}-]+)*")
    }
}
