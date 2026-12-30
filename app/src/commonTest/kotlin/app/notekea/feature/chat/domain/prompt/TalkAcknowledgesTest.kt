package app.notekea.feature.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

class TalkAcknowledgesTest {
    @Test
    fun `a thanks or a no to an offer is acknowledged in a few words`() {
        val talk = ConversePrompt.messages(
            "no thanks, just wanted to know",
            emptyList(),
            null
        )

        assertEquals(true, "only a thanks, a no to what you offered, or a goodbye" in talk.first().text)
    }

    @Test
    fun `what the chat did is told from its record, by one rule`() {
        val talk = ConversePrompt.messages("did you make that up?", emptyList(), null).first().text

        assertEquals(
            listOf(true, false),
            listOf("answer from that record alone" in talk, "whether it is real data" in talk)
        )
    }
}
