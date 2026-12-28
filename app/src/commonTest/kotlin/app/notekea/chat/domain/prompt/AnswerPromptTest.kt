package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

class AnswerPromptTest {
    // Review 2026-12-11: a code vault's answer quoting HttpStatusCode.NOT_FOUND was thrown away as not found.
    @Test
    fun `the not found reply is the word alone, never one an answer quotes from code`() {
        assertEquals(
            listOf(true, true, true, true, true, false, false, false, false, false, false, false),
            listOf(
                "NOT_FOUND",
                "**NOT_FOUND.**",
                "NOT_FOUND\n\nThe notes do not say.",
                "NOT_FOUND. The notes do not mention the price.",
                "**NOT_FOUND.** In den Notizen steht kein Preis.",
                "NOT_FOUND.value is 404 [1].",
                "NOT_FOUND is what it returns when the key is missing [1].",
                "The handler answers HttpStatusCode.NOT_FOUND for a missing note [1].",
                "It returns `NOT_FOUND` when the key is missing [1].",
                "```kotlin\nrespond(NOT_FOUND)\n```",
                "The API returns NOT_FOUND when the id is missing [1].",
                "Der Dienst antwortet mit:\n- OK\n- NOT_FOUND"
            ).map { AnswerPrompt.isNotFoundReply(it) }
        )
    }
}
