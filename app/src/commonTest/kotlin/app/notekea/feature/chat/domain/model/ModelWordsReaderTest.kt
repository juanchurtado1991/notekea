package app.notekea.feature.chat.domain.model

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.feature.chat.data.GhostModelJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ModelWordsReaderTest {
    private val engine = FakeLlmEngine()

    private suspend fun tagIn(text: String): String? =
        ModelWordsReader(llmEngine = engine, modelJson = GhostModelJson())
            .of(WordsQuestions.TAG, text)
            ?.get(key = "tag")

    @Test
    fun `words are given as the person wrote them, and ones they did not write are not read`() = runTest {
        engine.reply = { """{"tag":"leído"}""" }

        assertEquals(
            listOf("Leido", null),
            listOf("etiqueta como Leido mis libros", "tag my books").map {
                tagIn(it)
            }
        )
    }

    @Test
    fun `a question is asked once a turn of one text, and a reply cut short is not read`() = runTest {
        engine.reply = { """{"tag":"dinner"}""" }
        val reader = ModelWordsReader(engine, GhostModelJson())

        repeat(2) { reader.of(WordsQuestions.TAG, "tag it dinner") }

        val asked = engine.generated.size
        engine.reply = { """{"tag":"din""" }

        assertEquals(listOf(1, null), listOf(asked, tagIn("tag it dinner")))
    }
}
