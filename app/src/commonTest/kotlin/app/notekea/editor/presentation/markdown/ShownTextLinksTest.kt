package app.notekea.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import kotlin.test.Test
import kotlin.test.assertEquals

/** A wiki link the text field draws as a link opens its note when clicked; one written out is edited. */
class ShownTextLinksTest {
    // The developer's smoke of 2026-12-14: the links of the list the cursor was under did nothing.
    @Test
    fun `a link drawn as one names its note, one on the cursor's line or a heading of this note none`() {
        val note =
            "- [[Riesgos y Factores Críticos]]\n- [[Recipes/Arepas#Dough|the dough]]\n- [[#Top]] and text\n"

        val end = note.length

        val hidden = ShownTextBuilder().of(
            note = note,
            window = TextRange(0, end),
            revealed = TextRange(end, end)
        )

        val written = ShownTextBuilder().of(
            note = note,
            window = TextRange(0, end),
            revealed = TextRange(4, 4)
        )

        fun at(
            shown: ShownText,
            word: String
        ) = shown.linkAt(index = shown.text.indexOf(string = word) + 1)

        assertEquals(
            expected = listOf("Riesgos y Factores Críticos", "Recipes/Arepas", null, null, null),
            actual = listOf(
                at(hidden, "Riesgos"),
                at(hidden, "the dough"),
                at(hidden, "Top"),
                at(hidden, "text"),
                at(written, "Riesgos")
            )
        )
    }

    @Test
    fun `a link's first and last characters are on it, those beside it are not, and a table cell's names its note`() {
        val note = "see [[Note]]. | [[Recipes/Arepas\\|the arepas]] |\n"
        val end = note.length

        val shown = ShownTextBuilder().of(
            note = note,
            window = TextRange(0, end),
            revealed = TextRange(end, end)
        )

        val first = shown.text.indexOf(string = "Note")
        val last = first + "Note".length - 1
        val arepas = shown.text.indexOf(string = "arepas")

        assertEquals(
            expected = listOf(null, "Note", "Note", null, "Recipes/Arepas"),
            actual = listOf(first - 1, first, last, last + 1, arepas).map {
                shown.linkAt(index = it)
            }
        )
    }
}
