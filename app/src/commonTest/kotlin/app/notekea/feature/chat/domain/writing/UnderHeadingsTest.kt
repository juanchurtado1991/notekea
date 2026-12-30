package app.notekea.feature.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

class UnderHeadingsTest {
    @Test
    fun `a table's last row over dashes is no title, so the section runs past the rule`() {
        val before = "## Budget\n| Item | Cost |\n| - | - |\n| Rent | 870 |\n---\n\n## Other\nx"

        assertEquals(
            "## Budget\n| Item | Cost |\n| - | - |\n| Rent | 870 |\n---\n- new\n\n## Other\nx",
            placed(before, "## Budget\n- new")
        )
    }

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
            afters.map { "# Tasks\n$it- new\n\nNotes\n=====\nnote body" },
            afters.map {
                placed("# Tasks\n${it}Notes\n=====\nnote body", "# Tasks\n- new")
            }
        )
    }

    @Test
    fun `a title's words after a quoted heading or an item's code end the section above them`() {
        val afters = listOf("> # H\n", "- a\n  ```\n  x\n  ```\n")

        assertEquals(
            afters.map { "## Tasks\n$it- new\n\ntext\n=====\nbody" },
            afters.map {
                placed("## Tasks\n${it}text\n=====\nbody", "## Tasks\n- new")
            }
        )
    }

    @Test
    fun `a table with a link's pipe or an item's header ends at its rule, the section past it`() {
        val tables = listOf(
            "## Budget\n| a | b |\n| - | - |\n| [[X|y]] | 2 |\n",
            "## Budget\n| a | b |\n| - | - |\n| ![[cat.png|100]] | 2 |\n| 3 | 4 |\n",
            "## Plan\n- | a | b |\n  | - | - |\n  | 1 | 2 |\n"
        )

        assertEquals(
            tables.map { "$it---\n- new\n\n## Other\nx" },
            tables.map {
                placed("$it---\n\n## Other\nx", it.lineSequence().first() + "\n- new")
            }
        )
    }

    @Test
    fun `a long table is read once, not once per row`() {
        val rows = (1..LONG_TABLE).joinToString("") { "| [[Item $it]] | $it |\n" }
        val before = "## Budget\n| a | b |\n| - | - |\n$rows---\n\n## Next\nx"
        val mark = TimeSource.Monotonic.markNow()
        val text = placed(before, "## Budget\n- new")
        assertTrue("$rows---\n- new\n" in text)
        assertTrue(mark.elapsedNow() < LONG_TABLE_TIME)
    }

    @Test
    fun `the base's reading, a rule under a table or a lazy row ends no section, a title after code starts below it`() {
        val rules = listOf("- item\n| 1 | 2\n---\nbody", "a | b\n| - | - |\n| 1 | 2 |\n---\nbody")

        val titles = listOf(
            "    npm run build\n" to "Release\n---\nbody",
            "Steps:\n\n    make build\n" to "Release\n---\nbody"
        )

        assertEquals(
            rules.map { "## Plan\n$it\n- new\n" } +
                titles.map { (above, title) -> "## Plan\n$above- new\n\n$title" },
            rules.map { placed("## Plan\n$it", "## Plan\n- new") } +
                titles.map { (above, title) ->
                    placed("## Plan\n$above$title", "## Plan\n- new")
                }
        )
    }

    @Test
    fun `an item or a row joins the list right under its heading, and any other text goes at the section's end`() {
        val shopping = "# Shopping\n- bread\n\n## Fruit\n- apple\n\n## Cleaning\n- soap\n"
        val table = "# Gastos\n| Pan | 2 |\n\n## Casa\n- luz\n"

        assertEquals(
            listOf(
                shopping.replace("- bread\n", "- bread\n- milk\n"),
                table.replace("| Pan | 2 |\n", "| Pan | 2 |\n| Té | 3 |\n"),
                shopping + "Before noon.\n",
                table + "- agua\n"
            ),
            listOf(
                placed(shopping, "# Shopping\n- milk"),
                placed(table, "# Gastos\n| Té | 3 |"),
                placed(shopping, "# Shopping\nBefore noon."),
                placed(table, "# Gastos\n- agua")
            )
        )
    }

    private fun placed(before: String, added: String): String = UnderHeadings.placed(
        before,
        added
    ) { text, written -> "$text\n$written" }

    private companion object {
        const val LONG_TABLE = 5000
        val LONG_TABLE_TIME = 3.seconds
    }
}
