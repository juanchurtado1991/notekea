package app.notekea.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.editor.presentation.reading.ReadLink
import app.notekea.editor.presentation.reading.ReadModeLinks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A link the text field draws opens what it leads to when clicked, on the cursor's line too. */
class ShownTextLinksTest {
    // The developer's smoke of 2026-12-14: the links of the list the cursor was under did nothing.
    @Test
    fun `a link leads to its note or its address, a heading of this note and plain text nowhere`() {
        val note =
            "- [[Riesgos y Factores Críticos]]\n- [[Recipes/Arepas#Dough|the dough]]\n- [[#Top]] and text\n" +
                "- [site](https://a.b/#c) ![[a.pdf]]\n"

        val shown = shown(note = note, marks = ShownMarks.HIDDEN)

        assertEquals(
            expected = listOf(
                wiki(target = "Riesgos y Factores Críticos"),
                wiki(target = "Recipes/Arepas"),
                null,
                null,
                ReadLink.External(uri = "https://a.b/#c"),
                ReadLink.File(target = "a.pdf")
            ),
            actual = listOf("Riesgos", "the dough", "Top", "text", "site", "a.pdf").map {
                linkAt(
                    shown = shown,
                    index = shown.text.indexOf(string = it) + 1
                )
            }
        )

        val written = shown(note = note, marks = ShownMarks.WRITTEN)

        assertNull(
            actual = linkAt(
                shown = written,
                index = written.text.indexOf(string = "Riesgos") + 1
            ),
            message = "In Source a link is text"
        )
    }

    @Test
    fun `a link's first and last characters are on it, those beside it are not, and a table cell's names its note`() {
        val shown = shown(
            note = "see [[Note]]. | [[Recipes/Arepas\\|the arepas]] |\n",
            marks = ShownMarks.HIDDEN
        )

        val first = shown.text.indexOf(string = "Note")
        val last = first + "Note".length - 1
        val arepas = shown.text.indexOf(string = "arepas")
        val note = wiki(target = "Note")

        assertEquals(
            expected = listOf(null, note, note, null, wiki(target = "Recipes/Arepas")),
            actual = listOf(first - 1, first, last, last + 1, arepas).map {
                linkAt(shown = shown, index = it)
            }
        )
    }

    // In the cursor's block it looked like a link and a click on it did nothing.
    @Test
    fun `a file in a text is a link that opens it, and a picture is not, with each offset in its place`() {
        val note = "A ![[menu.pdf|The menu]] b ![[photo.png]]"
        val shown = shown(note = note, marks = ShownMarks.HIDDEN)
        val end = note.indexOf(string = " b ")

        assertEquals(
            expected = listOf(
                "A The menu b photo.png",
                ReadLink.File(target = "menu.pdf"),
                null
            ),
            actual = listOf(
                shown.text,
                linkAt(
                    shown = shown,
                    index = shown.text.indexOf(string = "The")
                ),
                linkAt(
                    shown = shown,
                    index = shown.text.indexOf(string = "photo")
                )
            )
        )

        assertEquals(
            expected = listOf(2, 2, 10, end),
            actual = listOf(
                shown.toShown(offset = 2),
                shown.toShown(offset = note.indexOf(string = "The menu")),
                shown.toShown(offset = end),
                shown.toNote(offset = 10)
            )
        )
    }

    @Test
    fun `an address alone is a link, without its brackets, and not twice when it is a link's text`() {
        val shown = shown(
            note = "- https://a.org.\n- <https://b.org>\n- [https://c.org](https://d.org) `https://e.org`",
            marks = ShownMarks.HIDDEN
        )

        val links = listOf("a.org", "b.org", "c.org", "e.org").map {
            linkAt(
                shown = shown,
                index = shown.text.indexOf(string = it)
            )
        }

        assertEquals(
            expected = listOf("https://a.org", "https://b.org", "https://d.org", null) to
                "• https://a.org.\n• https://b.org\n• https://c.org https://e.org",
            actual = links.map { (it as? ReadLink.External)?.uri } to shown.text
        )
    }

    private fun shown(note: String, marks: ShownMarks): ShownText = ShownTextBuilder().of(
        note = note,
        window = TextRange(start = 0, end = note.length),
        marks = marks
    )

    private fun linkAt(shown: ShownText, index: Int): ReadLink? = shown.linkAt(index = index)?.let {
        ReadModeLinks().linkOf(written = shown.written(element = it))
    }

    private fun wiki(target: String) = ReadLink.Note(target = target, kind = LinkKind.WIKI)
}
