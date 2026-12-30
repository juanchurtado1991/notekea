package app.notekea.feature.chat.domain.finish

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.feature.chat.data.GhostModelJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class AnswerNamesTest {
    private val engine = FakeLlmEngine().apply { cutsReplies = true }
    private val answerNames = AnswerNames(engine, GhostModelJson())

    private val guests = listOf("Ana", "Luis", "Marta", "Pablo", "Eva", "Jonas", "Olga", "Samuel", "Rosa", "Hugo") +
        listOf("Inés", "Bruno", "Clara", "Iker", "Nadia", "Tomás", "Vera", "Marco", "Lucía", "Emil") +
        listOf("Greta", "Oskar", "Paula", "Simón", "Alba", "Dario", "Elena", "Félix", "Irene", "Julia") +
        "The Extraordinary Travelling Orchestra of the Old Harbour of Saint Petersburg"

    @Test
    fun `an answer that names many is backed when each is written, and not when the last is not`() = runTest {
        val answer = "They all come: ${guests.joinToString()}."
        engine.reply = { guests.joinToString(",", "{\"names\":[", "],\"aside\":[]}") { "\"$it\"" } }

        assertEquals(
            listOf(true, false),
            listOf(guests, guests.dropLast(1)).map { found -> answerNames.isBacked("who comes?", answer, found) }
        )
        assertEquals(false, engine.options.any { "maxItems" in it.jsonSchema.orEmpty() })
    }

    @Test
    fun `a name that holds a bracket or quotes is read whole, and so are those after it`() = runTest {
        val answer = "Read: Dune [1965], The \"Red\" Book, Emma."
        engine.reply = { """{"names":["Dune [1965]","The \"Red\" Book","Emma"],"aside":[]}""" }

        assertEquals(
            listOf(true, false),
            listOf("Dune [1965], The \"Red\" Book, Emma", "Dune [1965], The \"Red\" Book")
                .map { found -> answerNames.isBacked("what did I read?", answer, listOf(found)) }
        )
    }

    @Test
    fun `an answer is backed only when the names it sets aside are written too, and when both lists are read`() =
        runTest {
            val answer = "Nora still has to sign; Bernardo already has."

            val replies = listOf(
                """{"names":["Nora"],"aside":["Bernardo"]}""",
                """{"names":["Nora"],"aside":["Someone else"]}""",
                """{"names":["Nora"]}"""
            )

            val backed = replies.map { reply ->
                engine.reply = { reply }

                listOf("Nora: to sign. Bernardo: signed.", "Nora: to sign.").map { found ->
                    answerNames.isBacked("who still has to sign?", answer, listOf(found))
                }
            }

            assertEquals(listOf(listOf(true, false), listOf(false, false), listOf(false, false)), backed)
        }
}
