package app.notekea.chat.domain.frame

import kotlin.test.Test
import kotlin.test.assertEquals

/** What a thing is called, by the task's own words, whatever the model gives for it. */
class FrameCountReplyTest {
    private fun nameOf(words: String, named: String?): Pair<String, Boolean> =
        FrameCountReply(FrameCount.ONE, words, "", isItem = false, named = named).let { it.name to it.isPointed }

    @Test
    fun `the name is of the words, blank for a note only pointed at, and all of them when the model gives others`() {
        assertEquals(
            listOf(
                "the shed" to false,
                "引っ越し" to false,
                "" to true,
                "das Budget" to false,
                "das Budget" to false,
                "" to false
            ),
            listOf(
                nameOf("the shed note", "the shed"),
                nameOf("引っ越しのメモ", "引っ越し"),
                nameOf("esa nota", " "),
                nameOf("das Budget", "Umzug"),
                nameOf("das Budget", null),
                nameOf("", null)
            )
        )
    }
}
