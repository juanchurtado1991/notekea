package app.notekea.core.domain.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

/** The one line grammar every reader shares: headings, list items, tasks and the prefix of quotes. */
class MarkdownSyntaxTest {
    @Test
    fun `a heading is one to six marks opening the line and a space or tab, as the editor shows it`() {
        val lines =
            listOf("# Title", "###\tDeep", "##   Spaced", "#", "#tag", "  # Indented", "####### Seven")

        assertEquals(
            expected = listOf(1 to "Title", 3 to "Deep", 2 to "Spaced", null, null, null, null),
            actual = lines.map { line ->
                MarkdownSyntax.HEADING.find(input = line)?.let {
                    it.groupValues[1].length to it.groupValues[2]
                }
            }
        )
    }

    @Test
    fun `a list item has a marker of up to nine digits, also in quotes and after a tab`() {
        val lines = listOf(
            "- a",
            "  * a",
            "+\ta",
            "12) a",
            "> - a",
            ">  > 1. a",
            "123456789. a",
            "1234567890. a",
            "-a",
            "plain"
        )

        assertEquals(
            expected = listOf(true, true, true, true, true, true, true, false, false, false),
            actual = lines.map { MarkdownSyntax.LIST_ITEM.containsMatchIn(input = it) }
        )
    }

    @Test
    fun `a task is a list item whose text starts with a box, its state in group 1`() {
        val lines = listOf(
            "- [ ] open",
            "> 1. [x] done",
            "* [X]",
            "- [x]done",
            "- [-] cancelled",
            "1234567890. [ ] too long a number",
            "[ ] no item"
        )

        assertEquals(
            expected = listOf(" ", "x", "X", null, null, null, null),
            actual = lines.map {
                MarkdownSyntax.TASK_LINE
                    .find(input = it)
                    ?.groupValues
                    ?.get(index = 1)
            }
        )
    }

    @Test
    fun `a list line keeps the tab after its marker, and every quote mark before it`() {
        assertEquals(
            expected = listOf(
                Triple("", "-\t", "a"),
                Triple(">  > ", "- ", "a"),
                Triple("> ", "1) ", "b")
            ),
            actual = listOf("-\ta", ">  > - a", "> 1) b").map { line ->
                ListLine.of(line = line).let { Triple(it.prefix, it.marker, it.content) }
            }
        )
    }

    @Test
    fun `a tag's name is read with its mark or without, and a model's marks all go when asked`() {
        assertEquals(
            expected = listOf("trip", "trip", "#trip", "trip"),
            actual = listOf(
                MarkdownSyntax.tagNameOf(written = "#trip"),
                MarkdownSyntax.tagNameOf(written = "trip"),
                MarkdownSyntax.tagNameOf(written = "##trip"),
                MarkdownSyntax.tagNameOf(written = "##trip#", isEveryMarkCut = true)
            )
        )

        assertEquals(
            expected = listOf(true, false, false),
            actual = listOf("#trip", "#", "trip").map { MarkdownSyntax.isTagWritten(word = it) }
        )
    }
}
