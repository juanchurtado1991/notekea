package app.notekea.chat.domain.frame

import kotlin.test.Test
import kotlin.test.assertEquals

/** The entries of a note's text: what they are, and the section each is in. */
class NoteEntriesTest {
    @Test
    fun `items, tasks and rows are entries of their section, and a table's heading row and its rule are not`() {
        val text = """
            # Home
            A line of text.
            1. Call the bank

            ## Bills
            | Bill | Paid |
            |---|---|
            | Water | no |
            - [ ] Pay the rent
            * Keep the receipts
        """.trimIndent()

        assertEquals(
            expected = listOf(
                listOf("1. Call the bank", NoteEntryKind.ITEM, "# Home", 1),
                listOf("| Water | no |", NoteEntryKind.ROW, "## Bills", 2),
                listOf("- [ ] Pay the rent", NoteEntryKind.TASK, "## Bills", 2),
                listOf("* Keep the receipts", NoteEntryKind.ITEM, "## Bills", 2)
            ),
            actual = NoteEntries
                .of(text = text)
                .map { listOf(it.line, it.kind, it.heading, it.section) }
        )
    }

    // The code review of 2026-11-30: a block list of tags was offered as the note's entries.
    @Test
    fun `the items of a list in the frontmatter are no entries`() {
        val text = "---\ntags:\n  - book\n  - meeting\n---\n# Dune\n\n- Read in October"

        assertEquals(
            expected = listOf("- Read in October"),
            actual = NoteEntries.of(text = text).map { it.line }
        )
    }

    // The code review of 2026-11-30: a tag line and a comment in code were headings, a line of code an entry.
    @Test
    fun `a tag line and a fenced block are no heading and hold no entry`() {
        val text = "## Orders\n#galleries\n- One\n```\n# comment\n- code\n```\n- Two"

        assertEquals(
            expected = listOf("- One" to "## Orders", "- Two" to "## Orders"),
            actual = NoteEntries.of(text = text).map {
                it.line to it.heading
            }
        )
    }

    // The code review of 2026-12-01: an empty row was taken for the table's rule, and the row above it dropped.
    @Test
    fun `an empty table row is no rule and no entry, and the row above it is one`() {
        val text = "| Bill | Paid |\n|---|---|\n| Water | no |\n|  |  |\n| Rent | yes |"

        assertEquals(
            expected = listOf("| Water | no |", "| Rent | yes |"),
            actual = NoteEntries.of(text = text).map { it.line }
        )
    }

    // The code review of 2026-12-20 (X1): only ``` fences were read, so a list in a ~~~ block was the note's.
    @Test
    fun `a list in a block of code fenced by tildes is no entry`() {
        val text = "# Setup\n~~~\n- not an entry\n~~~\n- Install the app"

        assertEquals(
            expected = listOf("- Install the app"),
            actual = NoteEntries.of(text = text).map { it.line }
        )
    }
}
