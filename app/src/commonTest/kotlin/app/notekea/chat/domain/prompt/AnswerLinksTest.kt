package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

/** An answer is asked to cite pages only when what it is written from writes an address. */
class AnswerLinksTest {
    @Test
    fun `an answer from the notes alone is not asked for links, and one from a page is`() {
        val asked = listOf(
            "read \"Greenhouse\": status active",
            "fetch https://en.wikipedia.org/wiki/Lisbon: 545,000"
        ).map { found ->
            FoundAnswerPrompt.answer("what is it?", listOf(found)).first().text
        }

        assertEquals(
            listOf(false, true, true, false),
            listOf(
                "[site](https://…)" in asked[0],
                "never as a link: no web page was read" in asked[0],
                "[site](https://…)" in asked[1],
                "never as a link" in asked[1]
            )
        )
    }
}
