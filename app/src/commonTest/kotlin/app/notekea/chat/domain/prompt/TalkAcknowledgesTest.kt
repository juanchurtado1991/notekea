package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 web 6 (batches 13 to 16, 2026-12-12): "no thanks, just wanted to know", after an offer to keep the web's
 * answer as a note, was answered that Notekea cannot act outside the app. A thanks or a no is acknowledged only.
 */
class TalkAcknowledgesTest {
    @Test
    fun `a thanks or a no to an offer is acknowledged in a few words`() {
        val talk = ConversePrompt.messages(
            message = "no thanks, just wanted to know",
            history = emptyList(),
            note = null
        )

        assertEquals(
            expected = true,
            actual = "a no to what you offered, or a goodbye: acknowledge it" in talk.first().text
        )
    }
}
