package app.notekea.feature.chat.domain.finish

import app.notekea.feature.chat.domain.language.FakeReplyLines
import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class CountryQuestionTest {
    private val question = CountryQuestion(FakeReplyLines())

    @Test
    fun `only what is answered to it is the country, in whichever language it was asked`() = runTest {
        val task = TurnTask("search online where I can buy a watch")
            .answered("Whom is it for?", "Jordan", listOf("Ana"))

        val asked = question.of(ReplyLanguage.entries.last())
        val answered = task.answered(asked.question, "Chile.", asked.options)

        val anywhere = task.answered(asked.question, asked.options.single(), asked.options)

        assertEquals(
            listOf(null to false, "Chile." to false, null to true),
            listOf(task, answered, anywhere).map { question.answeredIn(it)?.answer to question.isAnywhere(it) }
        )
    }
}
