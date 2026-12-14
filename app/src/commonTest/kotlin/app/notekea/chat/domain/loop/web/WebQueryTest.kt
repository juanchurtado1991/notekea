package app.notekea.chat.domain.loop.web

import app.notekea.chat.data.GhostModelJson
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What the web offer searches for (the developer, 2026-12-14): a question whole, a note's or a research's subject
 * without what is asked done with it, and never words the request does not write.
 */
class WebQueryTest {
    private val engine = FakeLlmEngine()
    private val query = WebQuery(llmEngine = engine, modelJson = GhostModelJson())

    private suspend fun queryOf(task: String, said: String): String? {
        engine.reply = { """{"query":"$said"}""" }
        return query.of(task = task)
    }

    @Test
    fun `the query is the model's, made only of the request's words`() = runTest {
        val queries = listOf(
            queryOf(
                task = "como arreglo un celular android?",
                said = "como arreglo un celular android"
            ),
            queryOf(task = "haz una nota sobre Ranas", said = "Ranas"),
            queryOf(
                task = "crea una nota sobre el origen de las especies",
                said = "el origen de las especies"
            ),
            queryOf(task = "investiga sobre la fotosíntesis", said = "la fotosintesis"),
            queryOf(task = "crea una nota sobre ranas", said = "ranas venenosas de Costa Rica"),
            queryOf(task = "crea una nota sobre ranas", said = "")
        )

        assertEquals(
            expected = listOf(
                "como arreglo un celular android",
                "Ranas",
                "el origen de las especies",
                "la fotosintesis",
                null,
                null
            ),
            actual = queries
        )
    }
}
