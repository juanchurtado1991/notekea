package app.notekea.chat.domain.writing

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

    // The review of 2026-12-19 (T11): a list numbered past an Int threw while the append was composed.
    @Test
    fun `a line under a list numbered with many digits takes the next number`() {
        // Ten digits make no list item, as CommonMark reads it (LineMarks): that list is a paragraph.
        val written =
            listOf("9. Mix\n10. Fold", "99999998. Mix\n99999999. Fold", "9999999998. Mix\n9999999999. Fold").map {
                ListedLine.of(text = "Rest it", body = it)
            }

        assertEquals(
            expected = listOf("11. Rest it", "100000000. Rest it", "Rest it"),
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

    // The first batch's web 6 (2026-12-16): the books added to the reading list were plain bullets under its boxes.
    @Test
    fun `bullets under a list of linked notes with boxes take its open box, under any other they stay`() {
        val books = "- Digital Minimalism (2019)\n- Slow Productivity (2024)"
        val boxed = "- [ ] [[Digital Minimalism]]\n- [ ] [[Slow Productivity]]"
        val reading = "- [x] [[Dune]]\n- [x] [[Sapiens]]"

        val written = listOf(
            books to reading,
            boxed to reading,
            books to "- Dune\n- Sapiens",
            books to "- [ ] Book the flights\n- [ ] Find a flat"
        ).map { (text, body) -> ListedLine.of(text = text, body = body) }

        assertEquals(
            expected = listOf(
                "- [ ] Digital Minimalism (2019)\n- [ ] Slow Productivity (2024)",
                boxed,
                books,
                books
            ),
            actual = written
        )
    }

    // The review of 2026-12-16: a remark under a reading list became a task to do.
    @Test
    fun `a remark under a list with boxes is no task`() {
        val remark = "- Ana recommended it."

        assertEquals(
            expected = remark,
            actual = ListedLine.of(text = remark, body = "- [ ] [[Dune]]\n- [x] [[Sapiens]]")
        )
    }
}
