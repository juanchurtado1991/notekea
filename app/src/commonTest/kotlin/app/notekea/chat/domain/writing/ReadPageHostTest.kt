package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** The site a read page is cited by: the app's one reading of a web address, never one of its own. */
class ReadPageHostTest {
    @Test
    fun `a page's site ends at a query and is in lower case`() {
        val hosts = listOf(
            "https://FAO.org/",
            "https://www.fao.org?lang=en",
            "https://user@fao.org:443#top"
        ).map { ReadPage(address = it, text = "").host }

        assertEquals(
            expected = List(size = 3) { "fao.org" },
            actual = hosts
        )
    }
}
