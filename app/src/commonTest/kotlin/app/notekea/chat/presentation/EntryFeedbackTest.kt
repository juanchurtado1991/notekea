package app.notekea.chat.presentation

import app.notekea.chat.domain.AnswerFeedback
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.FeedbackExpected
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.writing.SectionAsked
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.EntryFeedback
import kotlin.test.Test
import kotlin.test.assertEquals

/** The thumbs on a turn (the developer's design B with C, 2026-12-09): set, taken back, and what was expected. */
class EntryFeedbackTest {
    private val answered = ChatEntry(
        id = 1,
        question = "¿qué tareas tengo pendientes?",
        scope = ChatScope.VAULT,
        step = ChatStep.DONE,
        answer = "Book the flights.",
        sources = emptyList(),
        scopeName = null,
        outcome = TurnOutcome.ANSWERED,
        error = null
    )

    @Test
    fun `a thumb is set, the same thumb takes it back, and only a thumbs down keeps what was expected`() {
        val down = EntryFeedback.rated(entry = answered, isGood = false)
        val expected = EntryFeedback.expected(entry = down, expected = FeedbackExpected.WRONG_NOTE)
        val takenBack = EntryFeedback.rated(entry = expected, isGood = false)
        val up = EntryFeedback.rated(entry = answered, isGood = true)
        val upExpected = EntryFeedback.expected(entry = up, expected = FeedbackExpected.OTHER)

        assertEquals(
            expected = listOf(
                AnswerFeedback(isGood = false, expected = FeedbackExpected.WRONG_NOTE),
                null,
                AnswerFeedback(isGood = true)
            ),
            actual = listOf(expected.feedback, takenBack.feedback, upExpected.feedback)
        )
    }

    // Review of the feature: thumbs where the rating would be lost or come before anything happened.
    @Test
    fun `a turn is judged when finished and kept, never failed, waiting on a card or on its question`() {
        val failed = answered.copy(outcome = TurnOutcome.FAILED)
        val asked = answered.copy(options = listOf("Recipes", "Projects"))

        val pages = answered.copy(
            sectionAsked = SectionAsked(
                url = "https://a.example/docs",
                prefix = "/docs",
                count = 3,
                more = 0
            )
        )

        assertEquals(
            expected = listOf(true, false, false, false),
            actual = listOf(answered, failed, asked, pages).map {
                EntryFeedback.isJudged(entry = it)
            }
        )
    }
}
