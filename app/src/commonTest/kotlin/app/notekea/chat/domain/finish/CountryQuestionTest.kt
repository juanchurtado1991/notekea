package app.notekea.chat.domain.finish

import app.notekea.chat.domain.FakeReplyLines
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.turn.TurnTask
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class CountryQuestionTest {
    private val question = CountryQuestion(FakeReplyLines())

    // The review of 2026-12-23: "Jordan", typed for whom a gift is, set the country of the search.
    @Test
    fun `only what is answered to it is the country, in whichever language it was asked`() = runTest {
        val task = TurnTask("search online where I can buy a watch")
            .answered("Whom is it for?", "Jordan", listOf("Ana"))

        val asked = question.of(ReplyLanguage.entries.last())
        val answered = task.answered(asked.question, "Chile.", asked.options)

        val anywhere = task.answered(asked.question, asked.options.single(), asked.options)

        assertEquals(
            listOf(null to false, "${asked.question} Chile." to false, null to true),
            listOf(task, answered, anywhere).map { question.answeredIn(it) to question.isAnywhere(it) }
        )
    }
}
