package app.notekea.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.markdown.CalloutKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class ShownTextBuilderTest {
    private val builder = ShownTextBuilder()

    @Test
    fun `no line shows its marks, a list keeps a dot or its number`() {
        val shown = shown(note = NOTE)

        assertEquals(
            expected = "Title\nSome bold and soft text, code, Arepas and a site.\n• one\n1. two\nsaid",
            actual = shown.text
        )

        assertEquals(
            expected = listOf(
                "Title" to HighlightKind.HEADING_1,
                "bold" to HighlightKind.BOLD,
                "soft" to HighlightKind.ITALIC,
                "code" to HighlightKind.CODE_INLINE,
                "Arepas" to HighlightKind.WIKI_LINK,
                "site" to HighlightKind.LINK
            ),
            actual = shown
                .spans
                .sortedBy { it.start }
                .map {
                    shown.text.substring(startIndex = it.start, endIndex = it.end) to it.kind
                }
        )
    }

    @Test
    fun `an embedded file among text reads as its caption, or its name when it only asks for a width`() {
        val note =
            "See [[Arepas|the recipe]]\n![[plate.png|400]]\n![a plate](plate.png)\n![|80](b.png)"

        assertEquals(
            expected = "See the recipe\nplate.png\na plate\nb.png",
            actual = shown(note = note).text
        )
    }

    @Test
    fun `bold italic text, formats one in another and a bold link lose all their marks`() {
        val note = "***both*** **bold _soft_** ==lit== ~~old~~ **[[Recipes/Arepas|Arepas]]**"

        assertEquals(
            expected = "both bold soft lit old Arepas",
            actual = shown(note = note).text
        )
    }

    @Test
    fun `an escaped mark is text, and stays`() {
        val note = "\\*not italic\\* \\**nor bold\\** and *so \\* is*"

        assertEquals(
            expected = "\\*not italic\\* \\**nor bold\\** and so \\* is",
            actual = shown(note = note).text
        )
    }

    @Test
    fun `in Source and in a table's cell a line's marks are text, and in Source every mark is`() {
        val note = "# a **b**"

        assertEquals(
            expected = listOf(note, "# a b"),
            actual = listOf(ShownMarks.WRITTEN, ShownMarks.HIDDEN_IN_CELL).map {
                shown(note = note, marks = it).text
            }
        )
    }

    @Test
    fun `a callout's line leaves room for its icon in place of its type, and keeps its title`() {
        val shown = shown(note = "> [!tip]- Soak **them**\n> overnight\n>\n> - twice")

        assertEquals(
            expected = "${ShownText.ICON_ROOM}Soak them\novernight\n\n• twice",
            actual = shown.text
        )

        assertEquals(
            expected = listOf(CalloutKind.TIP to true),
            actual = shown.quotes.map {
                it.header?.kind to it.isTitled
            }
        )

        assertEquals(
            expected = shown.quotes.single(),
            actual = shown.wholeQuote
        )
    }

    @Test
    fun `the tag that makes a note a deck is not shown, the other tags are`() {
        assertEquals(
            expected = "\n\nabout #food and ",
            actual = shown(note = "#flashcards\n\nabout #food and #Flashcards").text
        )
    }

    @Test
    fun `a task keeps its brackets, for the box drawn over them, without its mark, in from its list`() {
        val note = "- [ ] buy\n  - [x] done\n* plain"

        assertEquals(
            expected = "[ ] buy\n\u2002\u2002[x] done\n• plain",
            actual = shown(note = note).text
        )
    }

    @Test
    fun `a code block loses its fences and keeps its text, and what is not a mark stays as written`() {
        val note = "```kotlin\nval a = **b**\n```\n---\n| a | b |"

        assertEquals(
            expected = "val a = **b**\n---\n| a | b |",
            actual = shown(note = note).text
        )
    }

    @Test
    fun `offsets go from the note to the shown text and back`() {
        val note = "intro\n\n# Title\n**bold** end"
        val start = note.indexOf(string = "# Title")

        val shown = builder.of(
            note = note,
            window = TextRange(start = start, end = note.length),
            marks = ShownMarks.HIDDEN
        )

        assertEquals(expected = "Title\nbold end", actual = shown.text)

        assertEquals(
            expected = 0,
            actual = shown.toShown(offset = start),
            message = "A hidden mark's start"
        )

        assertEquals(
            expected = 0,
            actual = shown.toShown(offset = start + 2),
            message = "A hidden mark's end"
        )

        assertEquals(
            expected = "Title\nbold".length,
            actual = shown.toShown(offset = note.indexOf(string = " end"))
        )

        assertEquals(
            expected = 0,
            actual = shown.toShown(offset = 0),
            message = "Before the window"
        )

        assertEquals(
            expected = start + 2,
            actual = shown.toNote(offset = 0),
            message = "A line's start is after its hidden mark"
        )

        assertEquals(
            expected = note.indexOf(string = "old"),
            actual = shown.toNote(offset = "Title\nb".length)
        )

        assertEquals(
            expected = note.indexOf(string = " end"),
            actual = shown.toNote(offset = "Title\nbold".length),
            message = "After the closing mark"
        )

        assertEquals(
            expected = note.length,
            actual = shown.toNote(offset = shown.text.length)
        )
    }

    @Test
    fun `the same text builds nothing new, another one does`() {
        val first = shown(note = NOTE)
        assertSame(expected = first, actual = shown(note = NOTE))
        assertNotSame(illegal = first, actual = shown(note = "$NOTE again"))
    }

    private fun shown(note: String, marks: ShownMarks = ShownMarks.HIDDEN): ShownText = builder.of(
        note = note,
        window = TextRange(start = 0, end = note.length),
        marks = marks
    )

    companion object {
        private const val PROSE =
            "Some **bold** and _soft_ text, `code`, [[Recipes/Arepas|Arepas]] and a [site](https://a.b)."
        private const val NOTE = "# Title\n$PROSE\n- one\n1. two\n> said"
    }
}
