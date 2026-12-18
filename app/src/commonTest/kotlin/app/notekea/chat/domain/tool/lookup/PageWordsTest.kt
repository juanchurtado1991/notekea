package app.notekea.chat.domain.tool.lookup

import kotlin.test.Test
import kotlin.test.assertEquals

/** What the model reads of a page: its words, a link by its words, and a start counted in them. */
class PageWordsTest {
    @Test
    fun `a link is read as its words, without its address`() {
        assertEquals(
            expected = "Buy it at the shop, or share it.",
            actual = PageWords.of(
                text = "Buy it at [the shop](https://a.org/kit?id=7), or [share it](https://b.org)."
            )
        )
    }

    @Test
    fun `a start counted in words reaches past link addresses and never ends inside a link`() {
        val text = "ab[cd](https://x.org/long/address)ef"
        val after = text.indexOf(string = "ef")

        assertEquals(
            expected = listOf(1, after, after + 1, text.length),
            actual = listOf(1, 3, 5, 50).map { PageWords.reach(text = text, count = it) }
        )
    }
}
