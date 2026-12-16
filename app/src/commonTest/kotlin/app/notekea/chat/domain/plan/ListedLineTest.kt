package app.notekea.chat.domain.plan

import kotlin.test.Test
import kotlin.test.assertEquals

/** A line added to a note that ends in a list is its next item (the second batch's web, 2026-12-16). */
class ListedLineTest {
    @Test
    fun `a short line under a list is its next item, its page linked in it`() {
        val link = "[a.org](https://a.org/x)"

        val written = listOf(
            "Hyperion" to "- [[Dune]]\n- [[Sapiens]]\n",
            "Hyperion\n\n$link" to "# Books\n\n- [x] [[Dune]]\n- [x] [[Sapiens]]",
            "Rest it" to "1. Mix\n2. Fold",
            "- Hyperion\n\n$link" to "- Dune\n- Sapiens",
            "The hotel is Hotel Baixa" to "- [ ] Book the flights\n- [ ] Find a flat",
            "Sow them ^sow\n\n$link" to "- Dune\n- Sapiens"
        ).map { (text, body) -> ListedLine.of(text = text, body = body) }

        assertEquals(
            expected = listOf(
                "- Hyperion",
                "- [ ] Hyperion ($link)",
                "3. Rest it",
                "- Hyperion ($link)",
                "- The hotel is Hotel Baixa",
                "Sow them ^sow\n\n$link"
            ),
            actual = written
        )
    }

    @Test
    fun `any other text, or one under no list, stays as it is`() {
        val list = "- Dune\n- Sapiens"

        val kept = listOf(
            "Hyperion" to "Books I like.\n\n- Dune",
            "Hyperion" to "- Dune\n- Sapiens\n\nThat is all.",
            "## More" to list,
            "![[cover.png]]" to list,
            "| Total | 3 |" to list,
            "#books" to list,
            "I read them all in spring." to list,
            "Two lines\nof a poem" to list
        )

        assertEquals(
            expected = kept.map { it.first },
            actual = kept.map { (text, body) -> ListedLine.of(text = text, body = body) }
        )
    }
}
