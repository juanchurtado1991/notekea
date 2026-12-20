package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** "Arepas" showed twice, as the note's title and as its first heading. */
class TitleHeadingTest {
    @Test
    fun `the text after a heading that repeats the note's name starts past the blank lines under it`() {
        val texts = listOf(
            "# Arepas\n\n## Ingredients",
            "# Arepas\n  Shape six balls",
            "# Arepas  ",
            "## Arepas\nText",
            "# Arepas de queso\nText",
            "Intro\n# Arepas",
            ""
        )

        assertEquals(
            expected = listOf(10, 9, 10, null, null, null, null),
            actual = texts.map { TitleHeading.endOf(text = it, title = "Arepas") }
        )
    }

    // A block runs to the next blank line or heading, so a line under the heading would be hidden with it.
    @Test
    fun `only a block that is the heading alone can be hidden`() {
        val blocks = listOf("# Arepas\n", "# Arepas", "# Arepas\nMix the flour", "# Dune\n")

        assertEquals(
            expected = listOf(true, true, false, false),
            actual = blocks.map { TitleHeading.isAlone(block = it, title = "Arepas") }
        )
    }

    // The review of the change: the cursor put on the blank line under the heading kept the heading's block open.
    @Test
    fun `a note opened under its heading has the cursor in the next block, so the heading stays hidden`() {
        val text = "# Arepas\n\n## Ingredients\n- 2 cups of flour"
        val start = requireNotNull(TitleHeading.endOf(text = text, title = "Arepas"))

        assertEquals(
            expected = 1,
            actual = NoteBlocks.of(text = text).at(offset = start)
        )
    }

    // Read by LineMarks: a heading closed by `#`, written after a tab or indented repeats the name too; `#Arepas` is
    // a tag.
    @Test
    fun `a title heading may be closed by its marks or written after a tab`() {
        assertEquals(
            expected = listOf(11, 9, null, 10),
            actual = listOf("# Arepas #\nText", "#\tArepas\nText", "#Arepas\nText", " # Arepas\nText").map {
                TitleHeading.endOf(text = it, title = "Arepas")
            }
        )
    }
}
