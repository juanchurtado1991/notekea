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
        val note = "- [[Riesgos y Factores Críticos]]\n- [[Recipes/Arepas#Dough|the dough]]\n- [[#Top]] and text\n" +
            "- [site](https://a.b/#c) ![[a.pdf]]\n"

        val shown = shown(note, ShownMarks.HIDDEN)

        assertEquals(
            listOf(
                wiki("Riesgos y Factores Críticos"),
                wiki("Recipes/Arepas"),
                null,
                null,
                ReadLink.External("https://a.b/#c"),
                ReadLink.File("a.pdf")
            ),
            listOf("Riesgos", "the dough", "Top", "text", "site", "a.pdf").map {
                linkAt(
                    shown,
                    shown.text.indexOf(string = it) + 1
                )
            }
        )

        val written = shown(note, ShownMarks.WRITTEN)

        assertNull(
            linkAt(
                written,
                written.text.indexOf(string = "Riesgos") + 1
            ),
            "In Source a link is text"
        )
    }

    @Test
    fun `a link's first and last characters are on it, those beside it are not, and a table cell's names its note`() {
        val shown = shown(
            "see [[Note]]. | [[Recipes/Arepas\\|the arepas]] |\n",
            ShownMarks.HIDDEN
        )

        val first = shown.text.indexOf("Note")
        val last = first + "Note".length - 1
        val arepas = shown.text.indexOf("arepas")
        val note = wiki("Note")

        assertEquals(
            listOf(null, note, note, null, wiki("Recipes/Arepas")),
            listOf(first - 1, first, last, last + 1, arepas).map {
                linkAt(shown, it)
            }
        )
    }

    // In the cursor's block it looked like a link and a click on it did nothing.
    @Test
    fun `a file in a text is a link that opens it, and a picture is not, with each offset in its place`() {
        val note = "A ![[menu.pdf|The menu]] b ![[photo.png]]"
        val shown = shown(note, ShownMarks.HIDDEN)
        val end = note.indexOf(" b ")

        assertEquals(
            listOf(
                "A The menu b photo.png",
                ReadLink.File("menu.pdf"),
                null
            ),
            listOf(
                shown.text,
                linkAt(
                    shown,
                    shown.text.indexOf("The")
                ),
                linkAt(
                    shown,
                    shown.text.indexOf("photo")
                )
            )
        )

        assertEquals(
            listOf(2, 2, 10, end),
            listOf(
                shown.toShown(2),
                shown.toShown(note.indexOf("The menu")),
                shown.toShown(end),
                shown.toNote(10)
            )
        )
    }

    @Test
    fun `an address alone is a link, without its brackets, and not twice when it is a link's text`() {
        val shown = shown(
            "- https://a.org.\n- <https://b.org>\n- [https://c.org](https://d.org) `https://e.org`",
            ShownMarks.HIDDEN
        )

        val links = listOf("a.org", "b.org", "c.org", "e.org").map {
            linkAt(
                shown,
                shown.text.indexOf(it)
            )
        }

        assertEquals(
            listOf("https://a.org", "https://b.org", "https://d.org", null) to
                "• https://a.org.\n• https://b.org\n• https://c.org https://e.org",
            links.map { (it as? ReadLink.External)?.uri } to shown.text
        )
    }

    private fun shown(note: String, marks: ShownMarks): ShownText = ShownTextBuilder().of(
        note,
        TextRange(0, note.length),
        marks
    )

    private fun linkAt(shown: ShownText, index: Int): ReadLink? = shown.linkAt(index)?.let {
        ReadModeLinks().linkOf(shown.written(it))
    }

    private fun wiki(target: String) = ReadLink.Note(target, LinkKind.WIKI)
}
