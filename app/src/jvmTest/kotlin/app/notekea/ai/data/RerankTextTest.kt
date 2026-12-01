package app.notekea.ai.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RerankTextTest {
    // A token every four characters, as the reranker counts plain words about.
    private fun tokensOf(text: String): Int = (text.length + CHARS_PER_TOKEN - 1) / CHARS_PER_TOKEN

    @Test
    fun `a text that fits beside its query is read whole`() {
        val text = "Arepas: two cups of corn flour and two and a half cups of warm water."
        assertEquals(expected = text, actual = fitted(text = text))
    }

    // The web exams of 2026-12-01: a page's paragraph of 7,400 tokens was refused, and scored nothing.
    @Test
    fun `a text longer than the context is read by its start, cut to fit`() {
        val text = "corn flour and warm water ".repeat(n = 1_200)
        val kept = fitted(text = text)

        assertTrue(
            actual = text.startsWith(prefix = kept) &&
                kept.isNotEmpty() &&
                tokensOf("$QUERY $kept") <= CONTEXT,
            message = "${kept.length} of ${text.length} characters"
        )
    }

    private fun fitted(text: String) = RerankText.fitted(
        query = QUERY,
        text = text,
        context = CONTEXT,
        tokensOf = ::tokensOf
    )

    private companion object {
        const val QUERY = "How much water do arepas take?"
        const val CONTEXT = 4_096
        const val CHARS_PER_TOKEN = 4
    }
}
