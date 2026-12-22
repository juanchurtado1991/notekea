package app.notekea.chat.domain

import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.SpokenLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

class ReplyLanguageTest {
    @Test
    fun `the chat's own lines are in the language of the question, in English when it cannot tell`() {
        assertEquals(
            listOf("es", "es", "en", "fr", "pt", "de", "it", "en"),
            listOf(
                "borra todas mis notas para siempre",
                "¿Cuánta agua lleva la masa?",
                "delete all my notes permanently",
                "bonjour, merci",
                "olá, obrigado",
                "hallo, danke",
                "ciao, grazie",
                "Dune"
            ).map { ReplyLanguage.of(it).tag }
        )
    }

    @Test
    fun `every language told by a message is one the chat replies in`() {
        val told = ReplyLanguage.entries.map { SpokenLanguage.of("in ${it.name.lowercase()} please") }
        assertEquals(ReplyLanguage.entries, told.map { ReplyLanguage.named(it) })
    }

    // The code review of 2026-12-01: "necesito recetas" was answered in Spanish under the app's lines in English, as
    // two detectors told the reply's language and the app's.
    @Test
    fun `the app's lines are in the language the reply is written in`() {
        val messages = listOf("necesito recetas", "quiero libros", "show me my notes", "¿qué leí?")

        assertEquals(
            listOf(true, true, false, true),
            messages.map {
                ReplyLanguage.of(text = it) == ReplyLanguage.SPANISH
            }
        )
    }

    // The code review of 2026-12-01: a language a question asks about is not the language it asks to be answered in.
    @Test
    fun `a language a question asks about is no reply's, and one asked for is`() {
        assertEquals(
            listOf("English", "English", "Spanish", "Spanish", "English"),
            listOf(
                "which of my notes are in Spanish?",
                "do I have any notes written in French?",
                "Answer in Spanish: what did I write about Lisbon?",
                "write it in Spanish please",
                "¿qué leí? en inglés por favor"
            ).map { SpokenLanguage.of(it) }
        )
    }

    // Words Spanish shares with others ("la", "de", "en") were counted for Spanish alone.
    @Test
    fun `words several languages share tell none of them`() {
        assertEquals(
            listOf("French", "French", "French", null, "Italian", "Portuguese", "Spanish", "Spanish"),
            listOf(
                "Quelles sont les recettes de la semaine ?",
                "Résume la réunion de lundi avec Paul de la banque",
                "Combien de pages de la thèse restent ?",
                "Welke recepten heb ik met kip en rijst en wat kost de maaltijd?",
                "quali sono le ricette della settimana",
                "o que decidimos na reunião de segunda",
                "que hay en la nota de Ana",
                "crea una nota sobre Lisboa"
            ).map { SpokenLanguage.of(it) }
        )
    }

    @Test
    fun `a short text made of words languages share is still told`() {
        assertEquals(
            listOf("Spanish", "Spanish", "Spanish"),
            listOf("notas de Ana", "nota de la casa", "abre la nota").map { SpokenLanguage.of(it) }
        )
    }
}
