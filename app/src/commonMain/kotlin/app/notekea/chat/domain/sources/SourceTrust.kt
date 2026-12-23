package app.notekea.chat.domain.sources

import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.memory.domain.SiteLine

/**
 * What the person thinks of a page's site, by domain: "fao.org" covers its pages and subdomains, "*.edu" a suffix. Of
 * the memory, only the app's own lines ([SiteLine]) trust a site or leave it out; one named in other words is
 * [Trust.MENTIONED].
 */
class SourceTrust(
    sources: Collection<String>,
    memory: List<MemoryLine>
) {
    private val lines = memory.filter { it.section == MemorySection.SOURCES }.map { it.text }
    private val trusted = (sources + listed(isTrusted = true)).map { siteOf(it) }
    private val untrusted = listed(isTrusted = false).map { siteOf(it) }

    private val mentioned = lines
        .flatMap { line ->
            SiteLine.namedIn(line) - (SiteLine.sitesOf(line, true) + SiteLine.sitesOf(line, false)).toSet()
        }.map { siteOf(it) }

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

            mentioned.any {
                covers(it, site)
            } -> Trust.MENTIONED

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

    private fun listed(isTrusted: Boolean): List<String> = lines.flatMap { SiteLine.sitesOf(it, isTrusted) }

    private fun siteOf(domain: String): String = domain.lowercase().removePrefix(WWW)

    enum class Trust {
        TRUSTED,
        NOT_TRUSTED,

        /** The memory names the site but does not say which: the person is asked before it is read, always. */
        MENTIONED,
        NEW
    }

    private companion object {
        const val WWW = "www."

        // Letters of any script, for a site written in its own ("café.com").
        val HOST = Regex("[\\p{L}\\p{N}-]+(\\.[\\p{L}\\p{N}-]+)*+")
    }
}
