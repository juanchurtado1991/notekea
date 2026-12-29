package app.notekea.chat.domain

import app.notekea.chat.domain.answer.AnswerCitations
import app.notekea.chat.domain.writing.TextParts
import kotlin.test.Test
import kotlin.test.assertEquals

/** A long pasted text is read whole, a long number in brackets is no citation. */
class CodeReviewChatTest {
    @Test
    fun `a text pasted as one long paragraph is read whole, in parts, and a long number in brackets is no citation`() {
        val line = "A fact about the harvest. ".repeat(10)
        val text = List(size = 80) { line }.joinToString("\n")
        val parts = TextParts.of(text)

        assertEquals(
            listOf<Any>(true, true, "See [202311081234]."),
            listOf(
                parts.size > 1,
                parts.sumOf { it.length } >= text.length - parts.size * 2 - 80,
                AnswerCitations.of("See [202311081234].", emptyList()).text
            )
        )
    }
}
