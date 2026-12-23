package app.notekea.chat.domain

import app.notekea.chat.domain.language.ReplyLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

class ReplyLanguageTest {
    @Test
    fun `the app's lines are in the language the model names, in English when it has none of theirs`() {
        assertEquals(
            ReplyLanguage.entries + listOf(ReplyLanguage.PORTUGUESE, ReplyLanguage.ENGLISH, ReplyLanguage.ENGLISH),
            listOf(
                "English",
                "Spanish",
                "French",
                "Portuguese",
                "German",
                "Italian",
                "Brazilian Portuguese",
                "Dutch",
                null
            ).map { ReplyLanguage.named(it) }
        )
    }
}
