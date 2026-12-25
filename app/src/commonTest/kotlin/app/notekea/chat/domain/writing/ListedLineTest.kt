package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** A line added to a note that ends in a list is its next item. */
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
            "Sow them ^sow\n\n$link" to "- Dune\n- Sapiens",
            "- [ ] Prune 📅 2026-12-30\n\n$link" to "- [ ] Sow\n- [ ] Water"
        ).map { (text, body) -> ListedLine.of(text, body) }

        assertEquals(
            listOf(
                "- Hyperion",
                "- [ ] Hyperion ($link)",
                "3. Rest it",
                "- Hyperion ($link)",
                "- The hotel is Hotel Baixa",
                "- Sow them ($link) ^sow",
                "- [ ] Prune ($link) 📅 2026-12-30"
            ),
            written
        )
    }

    // A page's long address made a short tip a paragraph of its own under the list.
    @Test
    fun `an item is as long as it reads, whatever the address its link has`() {
        val link = "[a.org](https://a.org/${"garden/".repeat(30)})"
        val words = "words ".repeat(30).trim()

        assertEquals(
            listOf("- Prune in spring $link", "- [ ] Prune in spring $link", words),
            listOf(
                ListedLine.of("Prune in spring $link", "- Dune\n- Sapiens"),
                ListedLine.of("- Prune in spring $link", "- [ ] [[Dune]]\n- [ ] [[Sapiens]]"),
                ListedLine.of(words, "- Dune\n- Sapiens")
            )
        )
    }

    // The review of 2026-12-19 (T11): a list numbered past an Int threw while the append was composed.
    @Test
    fun `a line under a list numbered with many digits takes the next number`() {
        // Ten digits make no list item, as CommonMark reads it (LineMarks): that list is a paragraph.
        val written =
            listOf("9. Mix\n10. Fold", "99999998. Mix\n99999999. Fold", "9999999998. Mix\n9999999999. Fold").map {
                ListedLine.of("Rest it", it)
            }

        assertEquals(
            listOf("11. Rest it", "100000000. Rest it", "Rest it"),
            written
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
            kept.map { it.first },
            kept.map { (text, body) -> ListedLine.of(text, body) }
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
        ).map { (text, body) -> ListedLine.of(text, body) }

        assertEquals(
            listOf(
                "- [ ] Digital Minimalism (2019)\n- [ ] Slow Productivity (2024)",
                boxed,
                books,
                books
            ),
            written
        )
    }

    // The review of 2026-12-16: a remark under a reading list became a task to do.
    @Test
    fun `a remark under a list with boxes is no task`() {
        val remark = "- Ana recommended it."

        assertEquals(
            remark,
            ListedLine.of(remark, "- [ ] [[Dune]]\n- [x] [[Sapiens]]")
        )
    }

    // The review of 2026-12-25: the page's link after its full stop made a remark an item, and a task to do.
    @Test
    fun `a sentence is one with its page linked after it, under a list or under tasks`() {
        val link = "[a.org](https://a.org/x)"

        val remarks = listOf(
            "It opens at 9. $link" to "- Dune\n- Sapiens",
            "It opens at 9. ($link) $link ^open" to "- Dune\n- Sapiens",
            "- Ana recommended it. $link" to "- [ ] [[Dune]]\n- [x] [[Sapiens]]"
        )

        // Under sentences with their pages linked, one more is the next item.
        val listed = ListedLine.of("It opens at 9. $link", "- It is far. $link\n- It is cheap. $link")

        assertEquals(
            remarks.map { (text, _) -> text } + "- It opens at 9. $link",
            remarks.map { (text, body) -> ListedLine.of(text, body) } + listed
        )
    }
}
