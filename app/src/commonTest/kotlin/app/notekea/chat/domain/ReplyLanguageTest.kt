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
    fun `a text is in the language that has words of its own in it, whatever words it shares with others`() {
        assertEquals(
            listOf("French", "French", "French", "French", "Italian", "Portuguese", "Portuguese", "Spanish"),
            listOf(
                "Quelles sont les recettes de la semaine ?",
                "Résume la réunion de lundi avec Paul de la banque",
                "Combien de pages de la thèse restent ?",
                "J'ai terminé le rapport de la semaine",
                "quali sono le ricette della settimana",
                "o que decidimos na reunião de segunda",
                "cria uma nota com a lista de compras",
                "crea una nota sobre Lisboa"
            ).map { SpokenLanguage.of(it) }
        )
    }

    @Test
    fun `a text made only of words languages share is the first of them`() {
        val texts = listOf(
            "busca la receta de arepas",
            "renombra la carpeta de compras",
            "mover la receta de arepas a cocina",
            "Resume este documento por favor",
            "rename note Casa de la Playa",
            "que hay en la nota de Ana",
            "notas de Ana",
            "nota de la casa",
            "abre la nota",
            "terminé Dune"
        )

        assertEquals(texts.map { "Spanish" }, texts.map { SpokenLanguage.of(it) })
    }

    @Test
    fun `a Spanish name in an English request leaves it in English`() {
        assertEquals(
            listOf("English", "English", "English"),
            listOf(
                "summarize my notes in Casa de la Playa",
                "move note to Casa de Campo",
                "notes about Casa de la Playa"
            ).map { SpokenLanguage.of(it) }
        )
    }

    @Test
    fun `a few shared words among many others tell no language`() {
        assertEquals(
            null,
            SpokenLanguage.of("Welke recepten heb ik met kip en rijst en wat kost de maaltijd?")
        )
    }

    @Test
    fun `the letters of an address tell no language`() {
        assertEquals("Spanish", SpokenLanguage.of("recorta esta página para mis notas: https://x.com/docs/overview"))
    }
}
