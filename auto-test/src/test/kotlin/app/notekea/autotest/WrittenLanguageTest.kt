package app.notekea.autotest

import app.notekea.autotest.cases.m3.WrittenLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

/** How a chat case tells the language of a reply, whose words it cannot know. */
class WrittenLanguageTest {
    @Test
    fun `a reply is in the language of most of its clauses`() {
        val replies = listOf(
            "Tus notas tratan de recetas, de viajes y de proyectos.",
            "¡Hola! ¿En qué puedo ayudarte con tus notas?",
            "Tus notas tratan de recetas y de viajes. Una de las notas es de Lisboa: What to do in the city."
        )

        assertEquals(replies.map { "Spanish" }, replies.map { WrittenLanguage.of(it) })
    }

    // The chat takes "in Spanish" for a request of that language: an English reply that said it passed for Spanish.
    @Test
    fun `an English reply that names Spanish is not in Spanish, and one of a few figures tells nothing`() {
        val replies = listOf(
            "Here it is in Spanish: your notes are about recipes. They are in the folder of the trips.",
            "I can say it in Spanish. Your notes are about recipes.",
            "5 min"
        )

        assertEquals(listOf("English", null, null), replies.map { WrittenLanguage.of(it) })
    }
}
