package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** A source cited once, not after every line of a note written from it alone. */
class CitedOnceTest {
    private val written =
        """
        ### Ingredientes
        * **2 tazas** de harina de maíz [[Arepas]]
        * **1 cucharadita** de sal [[Recipes/Arepas]].

        Se trata de [[Arepas]] venezolanas.
        """.trimIndent()

    @Test
    fun `a note written from one note cites it once at its end, a link inside a sentence stays`() {
        assertEquals(
            """
            ### Ingredientes
            * **2 tazas** de harina de maíz
            * **1 cucharadita** de sal.

            Se trata de [[Arepas]] venezolanas.

            [[Arepas]]
            """.trimIndent(),
            CitedOnce.of(written, listOf("[[Arepas]]"))
        )
    }

    @Test
    fun `a note written from several notes or a page keeps a citation after each point`() {
        val notes = listOf("[[Arepas]]", "[[Pancakes]]")
        val page = listOf("[https://a.org](https://a.org)")
        val cited = listOf(notes, page)

        assertEquals(
            listOf(written, written),
            cited.map { CitedOnce.of(written, it) }
        )
    }

    @Test
    fun `a note cited with its accents written two ways is cited once`() {
        assertEquals(
            "Two spoons.\nOne cup.\n\n[[Cafe\u0301]]",
            CitedOnce.of("Two spoons. [[Caf\u00E9]]\nOne cup. [[Food/Cafe\u0301]]", listOf("[[Cafe\u0301]]"))
        )
    }

    @Test
    fun `a note cited by its path is cited once where the text writes its name alone`() {
        assertEquals(
            "Two spoons.\n\n[[Food/Arepas]]",
            CitedOnce.of("Two spoons. [[Arepas]]", listOf("[[Food/Arepas]]"))
        )
    }

    // The review of the fix: a line of the link alone, a label, an embed and code keep what they write.
    @Test
    fun `a link a line needs, an embed and code are left, and a link in another case is cut`() {
        val text =
            """
            - [[Arepas]]
            Source: [[Arepas]]
            ![[Arepas]]
            ```
            val note = "x" [[Arepas]]
            ```
            Corn flour and water [[arepas]]
            """.trimIndent()

        val kept = text.replace(" [[arepas]]", "")

        assertEquals(
            "$kept\n\n[[Arepas]]",
            CitedOnce.of(text, listOf("[[Arepas]]"))
        )
    }
}
