package app.notekea.shell.data.chat

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** Text added under a heading the note has goes at the end of that section. */
class UnderHeadingsTest {
    // The eighth review of 2026-12-20: a table's last row over dashes was read as a title, which ended the section
    // before the table's end; GFM ends the table there and reads the dashes as a rule.
    @Test
    fun `a table's last row over dashes is no title, so the section runs past the rule`() {
        val before = "## Budget\n| Item | Cost |\n| - | - |\n| Rent | 870 |\n---\n\n## Other\nx"

        assertEquals(
            expected = "## Budget\n| Item | Cost |\n| - | - |\n| Rent | 870 |\n---\n- new\n\n## Other\nx",
            actual = placed(before = before, added = "## Budget\n- new")
        )
    }

    // The eighth review of 2026-12-20: the seventh's reading of a list item's or a quote's paragraph ran on past a
    // rule, code or a blank line, so `Notes` over `=====` was no heading and the section ran to the note's end.
    @Test
    fun `a title's words after a list, a quote, a rule or code end the section above it`() {
        val afters = listOf(
            "- a\n\n***\n",
            "- a\n***\n",
            "- a\n```\nx\n```\n",
            "* * *\n",
            "> quoted\n\n---\n",
            "- a\n\n```\n- code\n```\n"
        )

        assertEquals(
            expected = afters.map { "# Tasks\n$it- new\n\nNotes\n=====\nnote body" },
            actual = afters.map {
                placed(before = "# Tasks\n${it}Notes\n=====\nnote body", added = "# Tasks\n- new")
            }
        )
    }

    // The eighth review of 2026-12-20: `text` after a quoted heading or an item's code is a title, as intellij-markdown
    // reads it (SETEXT_1), so a section of a lower level ends before it.
    @Test
    fun `a title's words after a quoted heading or an item's code end the section above them`() {
        val afters = listOf("> # H\n", "- a\n  ```\n  x\n  ```\n")

        assertEquals(
            expected = afters.map { "## Tasks\n$it- new\n\ntext\n=====\nbody" },
            actual = afters.map {
                placed(before = "## Tasks\n${it}text\n=====\nbody", added = "## Tasks\n- new")
            }
        )
    }

    // The ninth review of 2026-12-20 found these read as a title, `- new` inside the table. As the base reads them
    // again since the thirteenth, a line that opens with a pipe is no title's words: the section runs past the rule.
    @Test
    fun `a table with a link's pipe or an item's header ends at its rule, the section past it`() {
        val tables = listOf(
            "## Budget\n| a | b |\n| - | - |\n| [[X|y]] | 2 |\n",
            "## Budget\n| a | b |\n| - | - |\n| ![[cat.png|100]] | 2 |\n| 3 | 4 |\n",
            "## Plan\n- | a | b |\n  | - | - |\n  | 1 | 2 |\n"
        )

        assertEquals(
            expected = tables.map { "$it---\n- new\n\n## Other\nx" },
            actual = tables.map {
                placed(
                    before = "$it---\n\n## Other\nx",
                    added = it.lineSequence().first() + "\n- new"
                )
            }
        )
    }

    // The ninth review of 2026-12-20: every line walked up the table above it, so a long table took seconds. No line
    // walks a table since the thirteenth (the base's reading): 5000 rows place at once.
    @Test
    fun `a long table is read once, not once per row`() {
        val rows = (1..LONG_TABLE).joinToString(separator = "") { "| [[Item $it]] | $it |\n" }
        val before = "## Budget\n| a | b |\n| - | - |\n$rows---\n\n## Next\nx"
        val mark = TimeSource.Monotonic.markNow()
        val text = placed(before = before, added = "## Budget\n- new")
        assertTrue(actual = "$rows---\n- new\n" in text)
        assertTrue(actual = mark.elapsedNow() < LONG_TABLE_TIME)
    }

    // The base's reading (a76cab840), the sub-cases of tests the thirteenth review deleted that hold as CommonMark
    // and GFM read them: dashes under a table or a list's lazy row are a rule, a title after indented code starts
    // below the code. Left out, the base's bug of a title of several lines and of indented code over dashes
    // (docs/code-review-2026-12-20.md, fourteenth review), and a quote's lazy line, a limit of the base.
    @Test
    fun `the base's reading, a rule under a table or a lazy row ends no section, a title after code starts below it`() {
        val rules = listOf(
            "- item\n| 1 | 2\n---\nbody",
            "a | b\n| - | - |\n| 1 | 2 |\n---\nbody"
        )

        val titles = listOf(
            "    npm run build\n" to "Release\n---\nbody",
            "Steps:\n\n    make build\n" to "Release\n---\nbody"
        )

        assertEquals(
            expected = rules.map { "## Plan\n$it\n- new\n" } +
                titles.map { (above, title) -> "## Plan\n$above- new\n\n$title" },
            actual = rules.map { placed(before = "## Plan\n$it", added = "## Plan\n- new") } +
                titles.map { (above, title) ->
                    placed(before = "## Plan\n$above$title", added = "## Plan\n- new")
                }
        )
    }

    private fun placed(before: String, added: String): String = UnderHeadings.placed(
        before = before,
        added = added
    ) { text, written -> "$text\n$written" }

    private companion object {
        const val LONG_TABLE = 5000
        val LONG_TABLE_TIME = 3.seconds
    }
}
