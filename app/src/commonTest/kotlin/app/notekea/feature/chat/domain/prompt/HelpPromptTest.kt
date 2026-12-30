package app.notekea.feature.chat.domain.prompt

import app.notekea.feature.chat.domain.replies.HelpTopic
import kotlin.test.Test
import kotlin.test.assertEquals

class HelpPromptTest {
    @Test
    fun `what the topics given do not cover is said to be unknown, never that Notekea cannot do it`() {
        val topic = HelpTopic("Create a note", "Press Ctrl+N.", null)

        val told = HelpPrompt
            .messages("can I export a note to Word?", listOf(topic), emptyList())
            .first()
            .text

        assertEquals(
            listOf(true, true, false),
            listOf(
                "cannot do something only where the guide says so" in told,
                "you do not know whether Notekea does it" in told,
                "say plainly that Notekea cannot" in told
            )
        )
    }
}
