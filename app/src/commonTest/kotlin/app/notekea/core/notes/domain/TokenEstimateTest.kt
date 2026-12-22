package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.index.TokenEstimate
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A text's size in tokens, estimated: never less than its characters or words suggest, at the
 * multilingual model's worst (`docs/history.md`, "Embedding models spike").
 */
class TokenEstimateTest {
    // Audit: without spaces a run of ideographs was one word, and counted half of what the model reads.
    @Test
    fun `scripts written without spaces count a token a character`() {
        assertEquals(
            8,
            TokenEstimate.of("日本語のテキスト")
        )

        assertEquals(
            5,
            TokenEstimate.of("สวัสดี".take(5))
        )

        assertEquals(
            2 + 2,
            TokenEstimate.of("中文abcd")
        )
    }

    @Test
    fun `a token every two characters, at least two a word, and nothing counts nothing`() {
        assertEquals(
            listOf(0, 8, 10),
            listOf(
                "",
                "Arepas are good",
                "a b c d e"
            ).map { TokenEstimate.of(it) }
        )
    }
}
