package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** The mark of a source: `[@2]`, in the ways a model writes it, and nothing a person writes. */
class SourceMarksTest {
    private val links = listOf("[[Soup]]", "[[Bread]]", "[[Rye]]")

    private fun linked(text: String): String = SourceMarks.linked(text) { links.getOrNull(it - 1) }

    @Test
    fun `one mark, several apart or together, and in brackets become their links`() {
        assertEquals(
            listOf(
                "Leeks [[Soup]].",
                "Leeks [[Soup]] [[Rye]]",
                "Leeks [[Soup]] [[Rye]], then",
                "Leeks ([[Soup]] [[Bread]]).",
                "(see [[Soup]])",
                "- Leeks\n[[Soup]] says",
                "| Leeks [[Soup]] | 2 |"
            ),
            listOf(
                "Leeks[@1] .",
                "Leeks [@1][@3]",
                "Leeks [@1, @3], then",
                "Leeks ([@1], [@2]).",
                "(see [@1])",
                "- Leeks\n[@1] says",
                "| Leeks [@1] | 2 |"
            ).map { linked(it) }
        )
    }

    @Test
    fun `a mark of no source goes with its space and brackets`() {
        assertEquals(
            listOf("Leeks.", "Leeks, then", "Leeks [[Soup]]", "- Leeks", "See .env"),
            listOf("Leeks [@9].", "Leeks ([@8][@9]), then", "Leeks [@9][@1]", "- [@7] Leeks", "See [@7] .env")
                .map { linked(it) }
        )
    }

    @Test
    fun `what a person writes in brackets is left to the letter`() {
        val own =
            "Boil [2] for 3 min , [[12]] [text][1] [1](https://a.example.org) arr[1] [^1] [@ana] ana@1.example\n" +
                "[1]: https://a.example.org"

        assertEquals(own, linked(own))
    }
}
