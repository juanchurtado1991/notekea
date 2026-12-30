package app.notekea.feature.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

class ReadPageHostTest {
    @Test
    fun `a page's site ends at a query and is in lower case`() {
        val hosts = listOf(
            "https://FAO.org/",
            "https://www.fao.org?lang=en",
            "https://user@fao.org:443#top"
        ).map { ReadPage(it, "").host }

        assertEquals(List(3) { "fao.org" }, hosts)
    }
}
