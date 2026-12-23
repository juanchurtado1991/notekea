package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.replies.HelpTopic
import kotlin.test.Test
import kotlin.test.assertEquals

/** Help is given a few topics of the guide, so what they do not cover is not known, never impossible. */
class HelpPromptTest {
    // "Can I export to Word?" whose topic was not among those found was told that Notekea cannot do it.
    @Test
    fun `what the topics given do not cover is said to be unknown, never that Notekea cannot do it`() {
        val topic = HelpTopic("Create a note", listOf("create a note"), "Press Ctrl+N.", null)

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
