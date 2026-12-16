package app.notekea.chat.domain

import app.notekea.chat.domain.prompt.AnswerPrompt
import kotlin.test.Test
import kotlin.test.assertEquals

/** How a reply is read as not found (Auto-Test 3.3-05, 2026-11-13). */
class AnswerPromptTest {
    @Test
    fun `a reply that says what was asked was not found in the notes is not found`() {
        assertEquals(
            // The code review of 2026-11-13: "No hay…", "There is no…" also begin answers, which cite.
            expected = listOf(true, true, false, false, false, true),
            actual = listOf(
                AnswerPrompt.isNotFound(text = "No dentist appointment was found in your notes or tasks."),
                AnswerPrompt.isNotFound(text = "No trips are mentioned in the notes."),
                AnswerPrompt.isNotFound(text = "No, the dough rests for five minutes [1]."),
                AnswerPrompt.isNotFound(text = "No hay azúcar en la lista de ingredientes [1]."),
                AnswerPrompt.isNotFound(text = "There is no sugar in the list of ingredients [2]."),
                AnswerPrompt.isNotFound(text = "No hay nada sobre el dentista en tus notas.")
            )
        )
    }

    // The web's evaluation, 2026-11-16: the notes said to lack a thing, with no word of the list after it, were not
    // read as not found, so the web was never offered; one that lacks it and still answers, citing, is an answer.
    @Test
    fun `a reply that says the notes lack what was asked is not found`() {
        assertEquals(
            expected = listOf(true, true, false),
            actual = listOf(
                AnswerPrompt.isNotFound(text = "The notes do not contain the cost of a metro ride in Lisbon."),
                AnswerPrompt.isNotFound(text = "Las notas no mencionan el precio del metro de Lisboa."),
                AnswerPrompt.isNotFound(text = "The notes do not give a fare, but the trip budget is 940 USD [1].")
            )
        )
    }

    // Held-out web 1 and 2 (2026-12-12): an answer says what the notes lack in any of its sentences, as a not found
    // reply says it alone; a whole answer does not.
    @Test
    fun `an answer says what the notes lack in one of its sentences`() {
        val answers = listOf(
            "Ghost is a serializer [1]. The notes do not say who wrote it.",
            "Ghost is a serializer [1].\nI could not find who wrote it in your notes.",
            "Las notas no indican el precio del tren.",
            "Ghost is a serializer [1]. It reads YAML [2].",
            "NOT_FOUND",
            // Practice web 13 and 12 (2026-12-15): a half answer, and a lack said in the perfect tense.
            "James Clear wrote the book, but the notes do not contain information regarding its release date.",
            "No he encontrado información sobre la distancia en tus notas.",
            "En las notas no se especifica el precio por metro del cuarzo.",
            // The first batch's web 5 (2026-12-15): the chat names its pages beside its notes, and no web was offered.
            "Las notas y páginas no contienen información sobre el costo; la nota Budget 2026 indica 4500.",
            // Practice web 1 (2026-12-16): a verb the list left out offered no web.
            "The notes do not specify how much water basil needs. The Garden plan note says early in the morning.",
            "No he podido encontrar el número de páginas de Dune en las notas actuales.",
            "The notes do not agree: Budget 2026 says 300, Trip to Lisbon says 450.",
            "Las notas no coinciden: el presupuesto dice 300."
        )

        assertEquals(
            expected = listOf(3, 11, 12),
            actual = answers.indices.filterNot { AnswerPrompt.saysLack(text = answers[it]) }
        )
    }
}
