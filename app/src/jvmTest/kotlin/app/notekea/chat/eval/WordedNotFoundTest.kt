package app.notekea.chat.eval

import kotlin.test.Test
import kotlin.test.assertEquals

/** How the exams read a reply as not found (Auto-Test 3.3-05, 2026-11-13). */
class WordedNotFoundTest {
    @Test
    fun `a reply that says what was asked was not found in the notes is not found`() {
        assertEquals(
            // The code review of 2026-11-13: "No hay…", "There is no…" also begin answers, which cite.
            expected = listOf(true, true, false, false, false, true),
            actual = listOf(
                WordedNotFound.isNotFound(text = "No dentist appointment was found in your notes or tasks."),
                WordedNotFound.isNotFound(text = "No trips are mentioned in the notes."),
                WordedNotFound.isNotFound(text = "No, the dough rests for five minutes [1]."),
                WordedNotFound.isNotFound(text = "No hay azúcar en la lista de ingredientes [1]."),
                WordedNotFound.isNotFound(text = "There is no sugar in the list of ingredients [2]."),
                WordedNotFound.isNotFound(text = "No hay nada sobre el dentista en tus notas.")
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
                WordedNotFound.isNotFound(text = "The notes do not contain the cost of a metro ride in Lisbon."),
                WordedNotFound.isNotFound(text = "Las notas no mencionan el precio del metro de Lisboa."),
                WordedNotFound.isNotFound(text = "The notes do not give a fare, but the trip budget is 940 USD [1].")
            )
        )
    }

    // The later rounds of the chat probe of 2026-11-11.
    @Test
    fun `a paraphrase is not found too`() {
        assertEquals(
            expected = listOf(true, true, true, true, false, false),
            actual = listOf(
                WordedNotFound.isNotFound(text = "No se menciona en los extractos cuántos libros terminaste."),
                WordedNotFound.isNotFound(text = "No se encontró información en los extractos sobre las recetas."),
                WordedNotFound.isNotFound(text = "The excerpts do not mention the owner."),
                WordedNotFound.isNotFound(
                    text = "No se puede determinar cuántos libros terminaste porque los fragmentos no lo indican [1]."
                ),
                WordedNotFound.isNotFound(text = "Ningún proyecto está atrasado según los fragmentos [1]."),
                WordedNotFound.isNotFound(text = "You wrote that the arepas need 2½ cups of water [1].")
            )
        )
    }

    @Test
    fun `a long reply that says the list does not tell is not found`() {
        assertEquals(
            expected = true,
            actual = WordedNotFound.isNotFound(
                text = "No se puede determinar cuántos libros terminaste ni cuál te gustó más, ya que la lista solo " +
                    "muestra los títulos y su estado de completado, pero no incluye información sobre tus " +
                    "preferencias personales [1]."
            )
        )
    }
}
