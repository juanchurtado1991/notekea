package app.notekea.shell.data.chat

import kotlin.test.Test
import kotlin.test.assertEquals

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

    private fun placed(before: String, added: String): String = UnderHeadings.placed(
        before = before,
        added = added
    ) { text, written -> "$text\n$written" }
}
