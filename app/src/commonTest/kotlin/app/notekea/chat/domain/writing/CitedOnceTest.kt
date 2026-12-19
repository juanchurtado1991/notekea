package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** "[[Arepas]]" after every line of a recipe written from Arepas alone (the user suite of 2026-12-08). */
class CitedOnceTest {
    private val written = """
        ### Ingredientes
        * **2 tazas** de harina de maíz [[Arepas]]
        * **1 cucharadita** de sal [[Recipes/Arepas]].

        Se trata de [[Arepas]] venezolanas.
    """.trimIndent()

    @Test
    fun `a note written from one note cites it once at its end, a link inside a sentence stays`() {
        assertEquals(
            expected = """
                ### Ingredientes
                * **2 tazas** de harina de maíz
                * **1 cucharadita** de sal.

                Se trata de [[Arepas]] venezolanas.

                [[Arepas]]
            """.trimIndent(),
            actual = CitedOnce.of(text = written, cited = listOf("[[Arepas]]"))
        )
    }

    @Test
    fun `a note written from several notes or a page keeps a citation after each point`() {
        val notes = listOf("[[Arepas]]", "[[Pancakes]]")
        val page = listOf("[https://a.org](https://a.org)")
        val cited = listOf(notes, page)

        assertEquals(
            expected = listOf(written, written),
            actual = cited.map { CitedOnce.of(text = written, cited = it) }
        )
    }

    // The review of the fix: a line of the link alone, a label, an embed and code keep what they write.
    @Test
    fun `a link a line needs, an embed and code are left, and a link in another case is cut`() {
        val text = """
            - [[Arepas]]
            Source: [[Arepas]]
            ![[Arepas]]
            ```
            val note = "x" [[Arepas]]
            ```
            Corn flour and water [[arepas]]
        """.trimIndent()

        val kept = text.replace(oldValue = " [[arepas]]", newValue = "")

        assertEquals(
            expected = "$kept\n\n[[Arepas]]",
            actual = CitedOnce.of(text = text, cited = listOf("[[Arepas]]"))
        )
    }
}
