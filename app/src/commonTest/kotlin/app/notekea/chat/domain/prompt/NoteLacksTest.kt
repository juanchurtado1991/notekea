package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

/** An answer that says one note lacks what was asked offers the web as "the notes do not say" does (2026-12-16). */
class NoteLacksTest {
    @Test
    fun `one note named as lacking what was asked is a lack, what a thing has not is none`() {
        val answers = listOf(
            "The **Garden plan** note does not specify when to plant them.",
            "**Dune** no indica el número de páginas.",
            "La nota Dune no menciona cuántas páginas tiene.",
            "It is for spring, but the Lisbon trip note doesn't mention the price.",
            "The recipe does not contain sugar.",
            "The **Budget** note does not give one figure: Kitchen says 4500, Garden 300.",
            "**Dune** is finished.",
            "The **Dune** note does not contain the page count.",
            "La nota Dune no tiene el número de páginas."
        )

        assertEquals(
            expected = listOf(0, 1, 2, 3, 7, 8),
            actual = answers.indices.filter { AnswerPrompt.saysNoteLacks(text = answers[it]) }
        )
    }
}
