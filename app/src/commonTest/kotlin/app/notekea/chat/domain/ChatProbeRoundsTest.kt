package app.notekea.chat.domain

import app.notekea.chat.domain.language.inLanguage
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import kotlin.test.Test
import kotlin.test.assertEquals

/** A not found reply kept in the chat's language (the later rounds of the chat probe of 2026-11-11). */
class ChatProbeRoundsTest {
    @Test
    fun `not found is kept in any language`() {
        val messages = listOf(
            ChatMessage(role = ChatRole.USER, text = "Q")
        )

        assertEquals(
            expected = true,
            actual = messages
                .inLanguage(language = "Spanish", kept = AnswerPrompt.NOT_FOUND)
                .last()
                .text
                .endsWith("When your reply is NOT_FOUND, write NOT_FOUND as it is.")
        )
    }
}
