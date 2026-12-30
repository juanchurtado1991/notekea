package app.notekea.core.web.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class WebHostTest {
    @Test
    fun `the site ends at the path, the query or the fragment, in lower case and without www`() {
        assertEquals(
            listOf("fao.org", "fao.org", "fao.org", "fao.org", "fao.org", "evil.com"),
            listOf(
                "https://www.fao.org/home/en",
                "https://FAO.org?lang=en",
                "https://WWW.fao.org#top",
                "https://fao.org:8443/data",
                "fao.org",
                "https://fao.org@evil.com/page"
            ).map { WebHost.of(it) }
        )
    }
}
