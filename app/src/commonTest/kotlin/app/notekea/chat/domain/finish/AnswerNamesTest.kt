package app.notekea.chat.domain.finish

import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The names of an answer, read whole however many it writes. */
class AnswerNamesTest {
    private val engine = FakeLlmEngine().apply { cutsReplies = true }
    private val answerNames = AnswerNames(engine)

    private val guests = listOf("Ana", "Luis", "Marta", "Pablo", "Eva", "Jonas", "Olga", "Samuel", "Rosa", "Hugo") +
        listOf("Inés", "Bruno", "Clara", "Iker", "Nadia", "Tomás", "Vera", "Marco", "Lucía", "Emil") +
        listOf("Greta", "Oskar", "Paula", "Simón", "Alba", "Dario", "Elena", "Félix", "Irene", "Julia") +
        "The Extraordinary Travelling Orchestra of the Old Harbour of Saint Petersburg"

    // At most twelve were listed, in 160 tokens: the rest was never looked for, and a list cut short made a true answer
    // pass for one that names what nothing found writes.
    @Test
    fun `an answer that names many is backed when each is written, and not when the last is not`() = runTest {
        val answer = "They all come: ${guests.joinToString()}."
        engine.reply = { guests.joinToString(",", "{\"names\":[", "]}") { "\"$it\"" } }

        assertEquals(
            listOf(true, false),
            listOf(guests, guests.dropLast(1)).map { found -> answerNames.isBacked(answer, found) }
        )
        assertEquals(false, engine.options.any { "maxItems" in it.jsonSchema.orEmpty() })
    }
}
