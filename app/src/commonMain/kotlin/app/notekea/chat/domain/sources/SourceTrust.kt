package app.notekea.chat.domain.sources

import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection

/**
 * Whether a page's site is trusted (`docs/agent-web.md`, "The pieces"): the vault's web sources and the domains the
 * memory trusts are, the ones it does not are not, and the rest are new, for the person to approve. By domain, as
 * people think of a source: "fao.org" covers its pages and subdomains, "*.edu" a suffix.
 */
class SourceTrust(
    sources: Collection<String>,
    memory: List<MemoryLine>
) {
    private val trusted: List<String>
    private val untrusted: List<String>

    init {
        val lines = memory.filter { it.section == MemorySection.SOURCES }
        val notTrusted = lines.filter { NOT.containsMatchIn(it.text) }
        untrusted = notTrusted.flatMap { domainsIn(it.text) }
        val own = sources.map { it.lowercase().removePrefix("www.") }
        trusted = own + (lines - notTrusted.toSet()).flatMap { domainsIn(it.text) }
    }

    fun of(domain: String): Trust {
        val site = domain.lowercase().removePrefix("www.")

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

    private fun domainsIn(text: String): List<String> = DOMAIN
        .findAll(input = text)
        .map { it.value.lowercase().removePrefix("www.") }
        .toList()

    enum class Trust { TRUSTED, NOT_TRUSTED, NEW }

    private companion object {
        val DOMAIN = Regex(
            "\\*\\.[a-z]{2,}|[a-z0-9][a-z0-9-]*(\\.[a-z0-9-]+)*\\.[a-z]{2,}",
            RegexOption.IGNORE_CASE
        )

        // Letters of any script, for a site written in its own ("café.com").
        val HOST = Regex("[\\p{L}\\p{N}-]+(\\.[\\p{L}\\p{N}-]+)*")

        val NOT = Regex(
            "\\bnot trusted\\b|\\bno confiable\\b|\\bno conf[ií]o\\b|\\bnever\\b|\\bnunca\\b",
            RegexOption.IGNORE_CASE
        )
    }
}
