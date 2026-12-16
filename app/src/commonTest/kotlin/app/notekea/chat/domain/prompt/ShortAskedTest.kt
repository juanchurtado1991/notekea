package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.plan.PastedText
import kotlin.test.Test
import kotlin.test.assertEquals

/** "solo dime si o no: la cocina ya está terminada?" was answered in 33 words (practice 9, 2026-12-16). */
class ShortAskedTest {
    @Test
    fun `the writer is told to keep to the length asked, and only then`() {
        val tasks = listOf(
            "solo dime si o no: la cocina ya está terminada?",
            "resume la llamada en una sola frase",
            "dune in ten words or 10 words",
            "author of dune, just the name",
            "tldr of the website launch",
            "cuánto llevo gastado en viajes?",
            "summarize the vendor call",
            "not just the total, each expense too",
            "resume el viaje en 500 palabras",
            "en que nota escribi una frase sobre el mar?",
            "describe dune, two sentences max",
            "qué es dune, máximo dos frases",
            "tell me about dune in at most 20 words",
            // The newest message's length alone is asked, and one a note's text writes is none.
            "dime en una frase qué es Dune${PastedText.GOES_ON}y quién lo escribió?"
        )

        val told = tasks.indices.filter { at ->
            FoundAnswerPrompt
                .answer(
                    task = tasks[at],
                    found = listOf("read \"Dune\": one word")
                )
                .last()
                .text
                .let {
                    "The task says how short" in it || "two sentences at most" in it
                }
        }

        assertEquals(
            expected = listOf(0, 1, 2, 3, 4, 10, 11, 12),
            actual = told
        )
    }
}
