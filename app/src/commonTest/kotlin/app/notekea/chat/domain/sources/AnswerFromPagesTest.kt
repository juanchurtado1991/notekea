package app.notekea.chat.domain.sources

import app.notekea.chat.domain.prompt.ConversePrompt
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LongText
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The model is told when a page or a note it is given is only its start. */
class AnswerFromPagesTest {
    private val engine = FakeLlmEngine().apply { isBounded = true }

    private suspend fun given(vararg texts: String): String {
        val pages = texts.mapIndexed { at, text -> ClippedPage(RelativePath("Page $at.md"), text) }
        AnswerFromPagesUseCase(engine)("when does it open?", pages).toList()
        return engine.generated.last().joinToString("\n") { it.text }
    }

    // The review of 2026-12-28: each page was cut at 4,000 characters, and answered from as if read whole.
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
    fun `a long note talked about is said to be cut, a short one is not`() {
        assertEquals(
            listOf(false, true),
            listOf("Short.", "Long. ".repeat(2_000)).map { text ->
                LongText.CUT in ConversePrompt.messages("what do you think?", emptyList(), "Diary" to text).last().text
            }
        )
    }
}
