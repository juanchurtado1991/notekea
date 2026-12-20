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

    // The ninth review of 2026-12-20: a row with a wiki link's or an embed's pipe stopped the walk up the table, and a
    // header on a list item's line was no row, so the rule under the table was a title and `- new` went inside it.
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

    // The ninth review of 2026-12-20: every line walked up the table above it, so a long table took seconds. The walk
    // runs only over an underline now: 5000 rows place at once (about 7 s before, well under 1 s now).
    @Test
    fun `a long table is read once, not once per row`() {
        val rows = (1..LONG_TABLE).joinToString(separator = "") { "| [[Item $it]] | $it |\n" }
        val before = "## Budget\n| a | b |\n| - | - |\n$rows---\n\n## Next\nx"
        val mark = TimeSource.Monotonic.markNow()
        val text = placed(before = before, added = "## Budget\n- new")
        assertTrue(actual = "$rows---\n- new\n" in text)
        assertTrue(actual = mark.elapsedNow() < LONG_TABLE_TIME)
    }

    // The tenth review of 2026-12-20: a row out of an item's table, or under a header of more cells than its delimiter
    // row, was read as a table's, so the title it makes over dashes did not end the section; a title's earlier words
    // are its own too (`x⏎first⏎second⏎---` is one title), so the section ends above them.
    @Test
    fun `a title of rows out of a table or of several lines ends the section above its first line`() {
        val titles = listOf(
            "| [[a|b]] | c |\n|---|---|\n| 1 | 2 |\n---\nbody" to "",
            "x\nfirst\nsecond\n---\nbody" to ""
        )

        assertEquals(
            expected = titles.map { (title, above) -> "## Plan\n$above- new\n\n$title" },
            actual = titles.map { (title, above) ->
                placed(before = "## Plan\n$above$title", added = "## Plan\n- new")
            }
        )
    }

    // The eleventh review of 2026-12-20: a line indented as code was read as a title's words, so `- new` went above
    // the code; it is a paragraph's only right under one (`Steps:⏎    make build`).
    @Test
    fun `indented code is no title's words but under a paragraph line`() {
        val sections = listOf(
            "    npm run build\nRelease\n---\nbody" to "    npm run build\n- new\n\nRelease\n---\nbody",
            "Steps:\n\n    make build\nRelease\n---\nbody" to "Steps:\n\n    make build\n- new\n\nRelease\n---\nbody",
            "Steps:\n    make build\nRelease\n---\nbody" to "- new\n\nSteps:\n    make build\nRelease\n---\nbody"
        )

        assertEquals(
            expected = sections.map { "## Plan\n${it.second}" },
            actual = sections.map {
                placed(before = "## Plan\n${it.first}", added = "## Plan\n- new")
            }
        )
    }

    // The twelfth review of 2026-12-20: dashes or equals under indented code were read as a setext title, so `- new`
    // split the code from them; indented code is never a title's words, so the section runs on to its end.
    @Test
    fun `dashes under indented code end no section`() {
        val sections = listOf(
            "    a\n    b\n---\nbody",
            "    a\n    b\n===\nbody",
            "x\n\n    a\n    b\n---\nbody"
        )

        assertEquals(
            expected = sections.map { "## Plan\n$it\n- new\n" },
            actual = sections.map { placed(before = "## Plan\n$it", added = "## Plan\n- new") }
        )
    }

    // The twelfth review of 2026-12-20: dashes under a list's or a quote's lazy line, or under a table with no opening
    // pipe, were a title, so the section ended above it; they are a rule, and the section runs on.
    @Test
    fun `dashes under a lazy line or a table with no opening pipe end no section`() {
        val sections = listOf(
            "- item\n| 1 | 2\n---\nbody",
            "> q\nlazy\n---\nbody",
            "a | b\n| - | - |\n| 1 | 2 |\n---\nbody"
        )

        assertEquals(
            expected = sections.map { "## Plan\n$it\n- new\n" },
            actual = sections.map { placed(before = "## Plan\n$it", added = "## Plan\n- new") }
        )
    }

    // The eleventh review of 2026-12-20: each row of a title's paragraph walked up the rows above it again, so 20000
    // rows of no table, or under a header of more cells than its delimiter row, took minutes; each run is read once.
    @Test
    fun `a long paragraph of rows is read once, not once per row`() {
        val rows = (1..LONGER_TABLE).joinToString(separator = "") { "| [[Item $it]] | $it |\n" }
        val heads = listOf("", "| a | b | c |\n| - | - |\n")
        val mark = TimeSource.Monotonic.markNow()

        val texts = heads.map {
            placed(before = "## Budget\n$it$rows---\n\n## Next\nx", added = "## Budget\n- new")
        }

        assertEquals(
            expected = heads.map { "## Budget\n- new\n\n$it$rows---" },
            actual = texts.map { it.substringBefore("\n\n## Next") }
        )

        assertTrue(actual = mark.elapsedNow() < LONG_TABLE_TIME)
    }

    private fun placed(before: String, added: String): String = UnderHeadings.placed(
        before = before,
        added = added
    ) { text, written -> "$text\n$written" }

    private companion object {
        const val LONG_TABLE = 5000
        const val LONGER_TABLE = 20000
        val LONG_TABLE_TIME = 3.seconds
    }
}
