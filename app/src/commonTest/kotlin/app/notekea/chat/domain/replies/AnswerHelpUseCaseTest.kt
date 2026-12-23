package app.notekea.chat.domain.replies

import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AnswerHelpUseCaseTest {
    private val engine = FakeLlmEngine()

    private val guide = HelpGuide.of("# Create a note\nPress {newNote}.\n\n# Tags\nWrite #tag.\n")

    private val answerHelp = AnswerHelpUseCase(engine, { guide })

    // The model was asked for the topics to say the question is of the guide, then again to answer it.
    @Test
    fun `the topics read already are answered from, and only those not read are asked for`() = runTest {
        engine.reply = { """{"topics":["1"]}""" }

        val calls = listOf(guide.topics.drop(1), null).map { read ->
            val before = engine.generated.size
            answerHelp("wie tagge ich?", "wie tagge ich?", emptyList(), emptyMap(), read = read).toList()
            engine.generated.drop(before)
        }

        assertEquals(
            listOf(1 to true, 2 to false),
            calls.map { made -> made.size to made.last().any { "Write #tag." in it.text } }
        )
    }
}
