package app.notekea.feature.chat.domain.sources

import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.web.domain.WebResult
import kotlin.test.Test
import kotlin.test.assertEquals

class SourceTrustTest {
    private fun line(text: String) = MemoryLine(
        MemorySection.SOURCES,
        text,
        null
    )

    private val trust = SourceTrust(
        listOf("www.lanacion.com.ar"),
        listOf(line("Trusted: fao.org, *.edu"), line("Not trusted: blogdetomates.com"))
    )

    @Test
    fun `the vault's sources and the memory's trusted domains are trusted, by subdomain and suffix too`() {
        assertEquals(
            List(4) { SourceTrust.Trust.TRUSTED },
            listOf("lanacion.com.ar", "www.fao.org", "news.fao.org", "mit.edu").map {
                trust.of(it)
            }
        )
    }

    @Test
    fun `a domain the memory does not trust is not trusted, and one it does not name is new`() {
        assertEquals(
            listOf(
                SourceTrust.Trust.NOT_TRUSTED,
                SourceTrust.Trust.NEW,
                SourceTrust.Trust.NEW
            ),
            listOf("blogdetomates.com", "blogverde.com", "notfao.org").map {
                trust.of(it)
            }
        )
    }

    @Test
    fun `a site a line names in other words is only mentioned, though the vault's sources hold it`() {
        val said = SourceTrust(
            listOf("x.com"),
            listOf(
                "Avoid x.com",
                "blogdetomates.com is not reliable",
                "Trusted: fao.org for crops, but avoid x.com"
            ).map { line(it) }
        )

        assertEquals(
            listOf(SourceTrust.Trust.MENTIONED, SourceTrust.Trust.MENTIONED, SourceTrust.Trust.TRUSTED),
            listOf("www.x.com", "blogdetomates.com", "fao.org").map { said.of(it) }
        )
    }

    @Test
    fun `a trusted suffix in an address's query, fragment or user is not its site`() {
        val domains = listOf(
            "https://evil.com?x=.fao.org",
            "https://evil.com#.fao.org",
            "https://evil.com\\.fao.org",
            "https://www.fao.org@evil.com/page",
            "https://user:pass@www.FAO.org:443/tomato"
        ).map { WebResult("", it, "").domain }

        assertEquals(
            listOf<Any>(listOf("evil.com", "evil.com", "evil.com", "evil.com", "fao.org"), SourceTrust.Trust.NEW),
            listOf(domains, trust.of("evil.com?x=.fao.org"))
        )
    }
}
