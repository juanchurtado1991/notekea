package app.notekea.shell.data.chat

import kotlin.test.Test
import kotlin.test.assertEquals

/** Text added under a heading the note has goes at the end of that section. */
class UnderHeadingsTest {
    // The seventh review of 2026-12-20: dashes under a list item's second line ended the section as a setext title;
    // in an item they are a rule, as CommonMark reads them.
    @Test
    fun `dashes under a list item that goes on are a rule, so the section runs past them`() {
        val before = "## Agenda\nfirst\n- One\n  two\n---\nlast"

        assertEquals(
            expected = "## Agenda\nfirst\n- One\n  two\n---\nlast\nnew\n",
            actual = UnderHeadings.placed(
                before = before,
                added = "## Agenda\nnew"
            ) { text, added -> "$text\n$added" }
        )
    }
}
