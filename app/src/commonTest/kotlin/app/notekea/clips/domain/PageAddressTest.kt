package app.notekea.clips.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** A page's address as one name, for the sections and their updates alike. */
class PageAddressTest {
    @Test
    fun `an address however it is written is one key, in its case only when asked`() {
        val written = listOf(
            "https://www.Site.com/Docs/Setup/",
            "https://site.com/docs/setup.md",
            "https://site.com/docs/_llms/setup.txt?x=1#top",
            "https://site.com/docs/setup/index/"
        )

        assertEquals(
            expected = listOf(setOf("site.com/docs/setup"), "/Docs/Setup"),
            actual = listOf(
                written.map { PageAddress.keyOf(address = it) }.toSet(),
                PageAddress.keyOf(address = "/Docs/Setup/index.html", isCaseKept = true)
            )
        )
    }

    // The code review of 2026-12-20 (S7): a section's links cut "/index" before the last slash, so "/a/index/"
    // and "/a/" were two pages, while the updates took them for one.
    @Test
    fun `a section lists a page once, with or without its index and last slash`() {
        val links = SectionLinks.within(
            url = "https://site.com/docs",
            candidates = listOf("https://site.com/docs/setup/", "https://site.com/docs/setup/index/")
        )

        assertEquals(expected = listOf("https://site.com/docs/setup/"), actual = links.urls)
    }
}
