package app.notekea.chat.domain.frame

import kotlin.test.Test
import kotlin.test.assertEquals

/** The names, numbers and codes a text writes, which tell one entry from another. */
class FrameWordsTest {
    @Test
    fun `a name is a word with a capital, and a number or a code is taken whole`() {
        assertEquals(
            listOf(
                setOf("ana", "11:00", "2026-038"),
                setOf("11:00", "2026-038")
            ),
            listOf(
                FrameWords.namesOf("call Ana at 11:00 about 2026-038"),
                FrameWords.codesOf("call Ana at 11:00 about 2026-038")
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "the Fraser job" was not told to be the one in Jobs.
    @Test
    fun `a word of three letters is the same as its plural, and no other word it starts`() {
        assertEquals(
            listOf(true, true, false, false),
            listOf(
                FrameWords.isSame("job", "jobs"),
                FrameWords.isSame("mes", "meses"),
                FrameWords.isSame("car", "card"),
                FrameWords.isSame("lab", "label")
            )
        )
    }

    // The code review of 2026-11-30: a number was one that starts it.
    @Test
    fun `a number is the same only as itself`() {
        assertEquals(
            listOf(true, false),
            listOf(
                FrameWords.isSame("1044", "1044"),
                FrameWords.isSame("1044", "104412")
            )
        )
    }

    // The code review of 2026-11-30: Luis was Luisa in the frame; the tools keep the looser match.
    @Test
    fun `a word is the same only as its endings, and alike as any it starts`() {
        assertEquals(
            listOf(true, true, true, false, false, true),
            listOf(
                FrameWords.isSame("cita", "citas"),
                FrameWords.isSame("cotizacion", "cotizaciones"),
                FrameWords.isSame("edit", "edited"),
                FrameWords.isSame("luis", "luisa"),
                FrameWords.isSame("plan", "planta"),
                FrameWords.isAlike("luis", "luisa")
            )
        )
    }

    // The code review of 2026-12-01: a second accent table, short of the notes' search's, left Zoë apart from Zoe.
    @Test
    fun `a word is folded as the notes' search folds it`() {
        assertEquals(
            setOf("zoe", "muller"),
            FrameWords.of("Zoë Müller")
        )
    }
}
