package app.notekea.chat.domain

import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.SpokenLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

class ReplyLanguageTest {
    @Test
    fun `the chat replies in Spanish to Spanish, and in English otherwise`() {
        assertEquals(
            expected = listOf(
                ReplyLanguage.SPANISH,
                ReplyLanguage.SPANISH,
                ReplyLanguage.ENGLISH,
                ReplyLanguage.ENGLISH
            ),
            actual = listOf(
                ReplyLanguage.of(text = "borra todas mis notas para siempre"),
                ReplyLanguage.of(text = "¿Cuánta agua lleva la masa?"),
                ReplyLanguage.of(text = "delete all my notes permanently"),
                ReplyLanguage.of(text = "Dune")
            )
        )
    }

    // The code review of 2026-12-01: "necesito recetas" was answered in Spanish under the app's lines in English, as
    // two detectors told the reply's language and the app's.
    @Test
    fun `the app's lines are in the language the reply is written in`() {
        val messages = listOf("necesito recetas", "quiero libros", "show me my notes", "¿qué leí?")

        assertEquals(
            expected = listOf(true, true, false, true),
            actual = messages.map {
                ReplyLanguage.of(text = it) == ReplyLanguage.SPANISH
            }
        )
    }

    // The code review of 2026-12-01: a language a question asks about is not the language it asks to be answered in.
    @Test
    fun `a language a question asks about is no reply's, and one asked for is`() {
        assertEquals(
            expected = listOf("English", "English", "Spanish", "Spanish", "English"),
            actual = listOf(
                "which of my notes are in Spanish?",
                "do I have any notes written in French?",
                "Answer in Spanish: what did I write about Lisbon?",
                "write it in Spanish please",
                "¿qué leí? en inglés por favor"
            ).map { SpokenLanguage.of(text = it) }
        )
    }
}
