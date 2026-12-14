package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Fresh 9 (batches 18w to 19c): "which note has the counters quote?" named the Vendor call alone, never its vendor
 * nor its counters. Asked which note holds something, the answer gives what the note writes of it.
 */
class FoundAnswerWhichNoteTest {
    @Test
    fun `an answer naming the note asked for gives what it writes of the thing asked`() {
        val asked = FoundAnswerPrompt
            .answer(
                task = "which note has the counters quote?",
                found = listOf("read \"Vendor call\":\nvendor: Stone & Co"),
                conclusion = ""
            )
            .first()
            .text

        assertEquals(
            expected = true,
            actual = "Asked which note holds something, name it and give what it writes of that thing" in asked
        )
    }
}
