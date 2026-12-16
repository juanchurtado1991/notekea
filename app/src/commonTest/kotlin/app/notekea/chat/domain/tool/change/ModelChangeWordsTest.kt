package app.notekea.chat.domain.tool.change

import app.notekea.chat.data.GhostModelJson
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The words of a change are the person's, in any language, and are asked once a turn. */
class ModelChangeWordsTest {
    private val engine = FakeLlmEngine()

    private fun wordsOf(task: String) =
        ModelChangeWords(llmEngine = engine, modelJson = GhostModelJson(), task = task)

    @Test
    fun `a tag is the one the person wrote, and one they did not write is none`() = runTest {
        engine.reply = { """{"tag":"#Leído"}""" }

        assertEquals(
            expected = listOf("Leído", ""),
            actual = listOf("etiqueta como #leído mis libros", "tag my books").map {
                wordsOf(task = it).tag()
            }
        )
    }

    @Test
    fun `what a new note is made from and holds is asked once a turn, a reply cut short says nothing`() =
        runTest {
            engine.reply = { """{"template":"o modelo Cliente","holds":""}""" }
            val words = wordsOf(task = "crie uma nota para Durand com o modelo Cliente")
            val said = List(size = 2) { words.newNote() }

            engine.reply = { """{"template":"o mod""" }
            val cut = wordsOf(task = "crie uma nota com o modelo Cliente").newNote()

            assertEquals(
                expected = listOf(NewNoteWords(template = "o modelo Cliente"), NewNoteWords(), 2),
                actual = listOf(said.distinct().single(), cut, engine.generated.size)
            )
        }
}
