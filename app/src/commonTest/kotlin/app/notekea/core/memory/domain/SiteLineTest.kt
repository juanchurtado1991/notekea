package app.notekea.core.memory.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** The line that says what the person thinks of a site: written and read by one rule. */
class SiteLineTest {
    @Test
    fun `a line written of a site is read back as what was said of it, and of nothing else`() {
        val lines = listOf(true, false).map { SiteLine.of("fao.org", it) }

        assertEquals(
            listOf(
                listOf("fao.org") to emptyList<String>(),
                emptyList<String>() to listOf("fao.org")
            ),
            lines.map {
                SiteLine.sitesOf(it, true) to SiteLine.sitesOf(it, false)
            }
        )
    }

    @Test
    fun `sites are found in any words, a version, an abbreviation and a name are none`() {
        assertEquals(
            listOf("x.com", "www.maps.example", "café.com", "*.edu"),
            SiteLine.namedIn("Avoid x.com. Read https://www.maps.example/a, café.com or *.edu, e.g. the FAO in v1.2")
        )
    }
}
