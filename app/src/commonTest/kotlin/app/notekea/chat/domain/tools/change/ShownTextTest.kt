package app.notekea.chat.domain.tools.change

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 web 5 on the 12B at 4 bits (batch 17t, 2026-12-13): the proposal listed an append cut mid-word, "…and trim
 * ba", and the model appended "ck the stems…" to finish it. A text is cut at a word and said whole.
 */
class ShownTextTest {
    @Test
    fun `a long text is cut at a word and said to be kept whole, a short one is as it is`() {
        val long =
            "Pinch off flower buds as soon as they appear and trim back the stems to encourage growth."

        assertEquals(
            expected = listOf(
                "Pinch off flower buds as soon as they appear and trim back… (89 characters in all, kept whole)",
                "Water early."
            ),
            actual = listOf(long, "Water early.").map { ShownText.of(text = it, max = 60) }
        )
    }
}
