package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

class AnswerPromptTest {
    // Review 2026-12-11: a code vault's answer quoting HttpStatusCode.NOT_FOUND was thrown away as not found.
    @Test
    fun `the not found reply is the word alone, never one an answer quotes from code`() {
        assertEquals(
            expected = listOf(true, true, true, false, false, false),
            actual = listOf(
                "NOT_FOUND",
                "**NOT_FOUND.**",
                "NOT_FOUND\n\nThe notes do not say.",
                "The handler answers HttpStatusCode.NOT_FOUND for a missing note [1].",
                "It returns `NOT_FOUND` when the key is missing [1].",
                "```kotlin\nrespond(NOT_FOUND)\n```"
            ).map { AnswerPrompt.isNotFoundReply(text = it) }
        )
    }
}
