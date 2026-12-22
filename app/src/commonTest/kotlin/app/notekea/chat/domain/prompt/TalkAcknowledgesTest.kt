package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

/** A thanks or a no is acknowledged only, never answered that Notekea cannot act outside the app. */
class TalkAcknowledgesTest {
    @Test
    fun `a thanks or a no to an offer is acknowledged in a few words`() {
        val talk = ConversePrompt.messages(
            "no thanks, just wanted to know",
            emptyList(),
            null
        )

        assertEquals(
            true,
            "only a thanks, a no to what you offered, or a goodbye" in talk.first().text
        )
    }
}
