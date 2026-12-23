package app.notekea.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.markdown.CalloutKind
import app.notekea.core.domain.markdown.ListGlyphs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class ShownTextBuilderTest {
    private val builder = ShownTextBuilder()

    @Test
    fun `no line shows its marks, a list keeps a dot or its number`() {
        val shown = shown(NOTE)

        assertEquals(
            "Title\nSome bold and soft text, code, Arepas and a site.\n• one\n1. two\nsaid",
            shown.text
        )

        assertEquals(
            listOf(
                "Title" to HighlightKind.HEADING_1,
                "bold" to HighlightKind.BOLD,
                "soft" to HighlightKind.ITALIC,
                "code" to HighlightKind.CODE_INLINE,
                "Arepas" to HighlightKind.WIKI_LINK,
                "site" to HighlightKind.LINK
            ),
            shown
                .spans
                .sortedBy { it.start }
                .map {
                    shown.text.substring(startIndex = it.start, endIndex = it.end) to it.kind
                }
        )
    }

    @Test
    fun `an embedded file with a caption and a width reads as its caption alone`() {
        assertEquals("The dough and The dough", shown("![[a.png|The dough|300]] and ![[a.png\\|The dough\\|80]]").text)
    }

    @Test
    fun `an embedded file among text reads as its caption, or its name when it only asks for a width`() {
        val note = "See [[Arepas|the recipe]]\n![[plate.png|400]]\n![a plate](plate.png)\n![|80](b.png)"

        assertEquals(
            "See the recipe\nplate.png\na plate\nb.png",
            shown(note).text
        )
    }

    @Test
    fun `bold italic text, formats one in another and a bold link lose all their marks`() {
        val note = "***both*** **bold _soft_** ==lit== ~~old~~ **[[Recipes/Arepas|Arepas]]**"

        assertEquals(
            "both bold soft lit old Arepas",
            shown(note).text
        )
    }

    @Test
    fun `an escaped mark is text, and stays`() {
        val note = "\\*not italic\\* \\**nor bold\\** and *so \\* is*"

        assertEquals(
            "\\*not italic\\* \\**nor bold\\** and so \\* is",
            shown(note).text
        )
    }

    @Test
    fun `in Source and in a table's cell a line's marks are text, and in Source every mark is`() {
        val note = "# a **b**"

        assertEquals(
            listOf(note, "# a b"),
            listOf(ShownMarks.WRITTEN, ShownMarks.HIDDEN_IN_CELL).map {
                shown(note, it).text
            }
        )
    }

    @Test
    fun `a callout's line leaves room for its icon in place of its type, and keeps its title`() {
        val shown = shown("> [!tip]- Soak **them**\n> overnight\n>\n> - twice")

        assertEquals(
            "${ListGlyphs.ICON_ROOM}Soak them\novernight\n\n• twice",
            shown.text
        )

        assertEquals(
            listOf(CalloutKind.TIP to true),
            shown.quotes.map {
                it.header?.kind to it.isTitled
            }
        )

        assertEquals(
            shown.quotes.single(),
            shown.wholeQuote
        )
    }

    @Test
    fun `the tag that makes a note a deck is not shown, the other tags are`() {
        assertEquals(
            "\n\nabout #food and ",
            shown("#flashcards\n\nabout #food and #Flashcards").text
        )
    }

    @Test
    fun `a task keeps its brackets, for the box drawn over them, without its mark, in from its list`() {
        val note = "- [ ] buy\n  - [x] done\n* plain"

        assertEquals(
            "[ ] buy\n\u2002\u2002[x] done\n• plain",
            shown(note).text
        )
    }

    @Test
    fun `a code block loses its fences and keeps its text, and what is not a mark stays as written`() {
        val note = "```kotlin\nval a = **b**\n```\n---\n| a | b |"

        assertEquals(
            "val a = **b**\n---\n| a | b |",
            shown(note).text
        )
    }

    @Test
    fun `offsets go from the note to the shown text and back`() {
        val note = "intro\n\n# Title\n**bold** end"
        val start = note.indexOf("# Title")

        val shown = builder.of(
            note,
            TextRange(start, note.length),
            ShownMarks.HIDDEN
        )

        assertEquals("Title\nbold end", shown.text)

        assertEquals(
            0,
            shown.toShown(start),
            "A hidden mark's start"
        )

        assertEquals(
            0,
            shown.toShown(start + 2),
            "A hidden mark's end"
        )

        assertEquals(
            "Title\nbold".length,
            shown.toShown(note.indexOf(" end"))
        )

        assertEquals(
            0,
            shown.toShown(0),
            "Before the window"
        )

        assertEquals(
            start + 2,
            shown.toNote(0),
            "A line's start is after its hidden mark"
        )

        assertEquals(
            note.indexOf("old"),
            shown.toNote("Title\nb".length)
        )

        assertEquals(
            note.indexOf(" end"),
            shown.toNote("Title\nbold".length),
            "After the closing mark"
        )

        assertEquals(
            note.length,
            shown.toNote(shown.text.length)
        )
    }

    @Test
    fun `the same text builds nothing new, another one does`() {
        val first = shown(NOTE)
        assertSame(first, shown(NOTE))
        assertNotSame(first, shown("$NOTE again"))
    }

    private fun shown(note: String, marks: ShownMarks = ShownMarks.HIDDEN): ShownText = builder.of(
        note,
        TextRange(0, note.length),
        marks
    )

    companion object {
        private const val PROSE =
            "Some **bold** and _soft_ text, `code`, [[Recipes/Arepas|Arepas]] and a [site](https://a.b)."
        private const val NOTE = "# Title\n$PROSE\n- one\n1. two\n> said"
    }
}
