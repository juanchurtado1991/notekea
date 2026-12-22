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
        1,
        "¿qué tareas tengo pendientes?",
        ChatScope.VAULT,
        ChatStep.DONE,
        "Book the flights.",
        emptyList(),
        null,
        TurnOutcome.ANSWERED,
        null
    )

    @Test
    fun `a thumb is set, the same thumb takes it back, and only a thumbs down keeps what was expected`() {
        val down = EntryFeedback.rated(answered, false)
        val expected = EntryFeedback.expected(down, FeedbackExpected.WRONG_NOTE)
        val takenBack = EntryFeedback.rated(expected, false)
        val up = EntryFeedback.rated(answered, true)
        val upExpected = EntryFeedback.expected(up, FeedbackExpected.OTHER)

        assertEquals(
            listOf(
                AnswerFeedback(false, FeedbackExpected.WRONG_NOTE),
                null,
                AnswerFeedback(true)
            ),
            listOf(expected.feedback, takenBack.feedback, upExpected.feedback)
        )
    }

    // Review of the feature: thumbs where the rating would be lost or come before anything happened.
    @Test
    fun `a turn is judged when finished and kept, never failed, waiting on a card or on its question`() {
        val failed = answered.copy(outcome = TurnOutcome.FAILED)
        val asked = answered.copy(options = listOf("Recipes", "Projects"))

        val pages = answered.copy(
            sectionAsked = SectionAsked(
                "https://a.example/docs",
                "/docs",
                3,
                0
            )
        )

        assertEquals(
            listOf(true, false, false, false),
            listOf(answered, failed, asked, pages).map {
                EntryFeedback.isJudged(it)
            }
        )
    }
}
