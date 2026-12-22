package app.notekea.chat.domain

import app.notekea.chat.domain.language.SpokenLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chat probe's rounds about language: which language a reply is in. */
class ChatProbeLanguageTest {
    @Test
    fun `a message too short to tell is in the chat's language, and a greeting tells alone`() {
        val spanish = listOf(
            ChatExchange("¿cuánta agua llevan las arepas?", "Dos tazas.")
        )

        assertEquals(
            listOf("Spanish", "Spanish", "French", null),
            listOf(
                SpokenLanguage.inChat("ok!", spanish),
                SpokenLanguage.inChat("gracias!", emptyList()),
                SpokenLanguage.inChat("merci", spanish),
                SpokenLanguage.inChat("ok!", emptyList())
            )
        )
    }
}
