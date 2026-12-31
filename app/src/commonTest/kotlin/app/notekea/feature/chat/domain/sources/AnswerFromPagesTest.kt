package app.notekea.feature.chat.domain.sources

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LongText
import app.notekea.feature.chat.domain.answer.AnswerStep
import app.notekea.feature.chat.domain.prompt.ConversePrompt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class AnswerFromPagesTest {
    private val engine = FakeLlmEngine().apply { isBounded = true }

    private suspend fun given(vararg texts: String): String {
        val pages = texts.mapIndexed { at, text -> ClippedPage(RelativePath("Page $at.md"), text) }
        AnswerFromPagesUseCase(engine)("when does it open?", pages).toList()
        return engine.generated.last().joinToString("\n") { it.text }
    }

    @Test
    fun `a page is given whole when it fits, and one cut to its room says so`() = runTest {
        val short = "Opening hours. ".repeat(400) + "It opens at nine."
        val long = "Opening hours. ".repeat(9_000) + "It opens at nine."

        assertEquals(
            listOf(listOf(true, false), listOf(false, true)),
            listOf(short, long).map { text ->
                val given = given(text)
                listOf("It opens at nine." in given, LongText.CUT in given)
            }
        )
    }

    @Test
    fun `the person is told which of the pages was cut`() = runTest {
        val pages = listOf("Short.", "Opening hours. ".repeat(9_000)).mapIndexed { at, text ->
            ClippedPage(RelativePath("Page $at.md"), text)
        }

        val steps = AnswerFromPagesUseCase(engine)("when does it open?", pages).toList()
        assertEquals(listOf(listOf("Page 1")), steps.filterIsInstance<AnswerStep.ReadInPart>().map { it.names })
    }

    @Test
    fun `a long note talked about is said to be cut, a short one is not`() {
        assertEquals(
            listOf(false, true),
            listOf("Short.", "Long. ".repeat(2_000)).map { text ->
                LongText.CUT in ConversePrompt.messages("what do you think?", emptyList(), "Diary" to text).last().text
            }
        )
    }
}
