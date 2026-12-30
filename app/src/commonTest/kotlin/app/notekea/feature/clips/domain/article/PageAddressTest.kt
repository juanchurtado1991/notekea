package app.notekea.feature.clips.domain.article

import app.notekea.feature.clips.domain.section.SectionLinks
import kotlin.test.Test
import kotlin.test.assertEquals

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
            listOf(setOf("site.com/docs/setup"), "/Docs/Setup"),
            listOf(written.map { PageAddress.keyOf(it) }.toSet(), PageAddress.keyOf("/Docs/Setup/index.html", true))
        )
    }

    @Test
    fun `a section lists a page once, with or without its index and last slash`() {
        val links = SectionLinks.within(
            "https://site.com/docs",
            listOf("https://site.com/docs/setup/", "https://site.com/docs/setup/index/")
        )

        assertEquals(listOf("https://site.com/docs/setup/"), links.urls)
    }
}
