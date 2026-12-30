package app.notekea.feature.chat.presentation

import app.notekea.feature.chat.domain.AnswerFeedback
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.FeedbackExpected
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.writing.SectionAsked
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatStep
import app.notekea.feature.chat.presentation.viewmodel.EntryFeedback
import kotlin.test.Test
import kotlin.test.assertEquals

class EntryFeedbackTest {
    private val answered = ChatEntry(
        1,
        "¿qué tareas tengo pendientes?",
        ChatScope.VAULT,
        ChatStep.WRITING,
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
