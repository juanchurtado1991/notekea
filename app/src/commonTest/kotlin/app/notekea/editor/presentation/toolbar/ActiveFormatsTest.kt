package app.notekea.editor.presentation.toolbar

import kotlin.test.Test
import kotlin.test.assertEquals

class ActiveFormatsTest {
    private val formats = ActiveFormats()

    @Test
    fun `plain text has no format`() {
        assertEquals(
            emptySet(),
            at("Mix the flour.", "flour")
        )
    }

    @Test
    fun `bold, italic, a wiki link and a tag mark their formats while the cursor is in them`() {
        val text = "Mix the **corn flour** with *warm* water, see [[Masa]] #recipe"

        assertEquals(
            listOf(
                setOf(ToolbarFormat.BOLD),
                setOf(ToolbarFormat.ITALIC),
                setOf(ToolbarFormat.NOTE_LINK),
                setOf(ToolbarFormat.TAG),
                emptySet()
            ),
            listOf("flour", "arm", "asa", "ecipe", "water").map {
                at(text, it)
            }
        )
    }

    @Test
    fun `a heading, a bulleted list and a checklist mark their line, with the words' formats`() {
        val text = "## Dough\n- **corn** flour\n- [x] warm water\nplain"

        assertEquals(
            listOf(
                setOf(ToolbarFormat.HEADING),
                setOf(ToolbarFormat.BULLET_LIST, ToolbarFormat.BOLD),
                setOf(ToolbarFormat.BULLET_LIST),
                setOf(ToolbarFormat.CHECKLIST),
                emptySet()
            ),
            listOf("ough", "orn", "flour", "warm", "plain").map {
                at(text, it)
            }
        )
    }

    @Test
    fun `only the cursor's line is read`() {
        assertEquals(
            emptySet(),
            at("**bold**\nplain\n- list", "plain")
        )
    }

    /** The formats with the cursor at the start of [words]. */
    @Test
    fun `a list item inside a quote marks its line too`() {
        assertEquals(
            listOf(setOf(ToolbarFormat.CHECKLIST), setOf(ToolbarFormat.BULLET_LIST)),
            listOf("> - [ ] buy", "> - milk").map {
                at(
                    it,
                    it.takeLast(3)
                )
            }
        )
    }

    private fun at(text: String, words: String): Set<ToolbarFormat> = formats.at(
        text,
        text.indexOf(words)
    )
}
