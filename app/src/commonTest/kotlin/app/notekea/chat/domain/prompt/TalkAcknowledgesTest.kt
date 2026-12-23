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

    // Two cases of one test, a text made up and one taken from notes, were each told with what to offer after.
    @Test
    fun `what the chat did is told from its record, by one rule`() {
        val talk = ConversePrompt.messages("did you make that up?", emptyList(), null).first().text

        assertEquals(
            listOf(true, false),
            listOf("answer from that record alone" in talk, "whether it is real data" in talk)
        )
    }
}
