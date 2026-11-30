package app.notekea.chat.domain.loop

import kotlin.test.Test
import kotlin.test.assertEquals

/** The names, numbers and codes a text writes, which tell one entry from another. */
class FrameWordsTest {
    @Test
    fun `a name is a word with a capital, and a number or a code is taken whole`() {
        assertEquals(
            expected = listOf(
                setOf("ana", "11:00", "2026-038"),
                setOf("11:00", "2026-038")
            ),
            actual = listOf(
                FrameWords.namesOf(text = "call Ana at 11:00 about 2026-038"),
                FrameWords.codesOf(text = "call Ana at 11:00 about 2026-038")
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "the Fraser job" was not told to be the one in Jobs.
    @Test
    fun `a word of three letters is the same as its plural, and no other word it starts`() {
        assertEquals(
            expected = listOf(true, true, false, false),
            actual = listOf(
                FrameWords.isSame(
                    one = "job",
                    other = "jobs"
                ),
                FrameWords.isSame(
                    one = "mes",
                    other = "meses"
                ),
                FrameWords.isSame(
                    one = "car",
                    other = "card"
                ),
                FrameWords.isSame(
                    one = "lab",
                    other = "label"
                )
            )
        )
    }

    // The code review of 2026-11-30: a number was one that starts it.
    @Test
    fun `a number is the same only as itself`() {
        assertEquals(
            expected = listOf(true, false),
            actual = listOf(
                FrameWords.isSame(
                    one = "1044",
                    other = "1044"
                ),
                FrameWords.isSame(
                    one = "1044",
                    other = "104412"
                )
            )
        )
    }
}
