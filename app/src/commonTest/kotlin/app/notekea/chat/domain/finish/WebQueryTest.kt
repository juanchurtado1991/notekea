package app.notekea.chat.domain.finish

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
    private val query = WebQuery(engine, GhostModelJson())

    private suspend fun queryOf(task: String, said: String): String? {
        engine.reply = { """{"query":"$said"}""" }
        return query.of(task)
    }

    @Test
    fun `the query is the model's, made only of the request's words`() = runTest {
        val queries = listOf(
            queryOf(
                "como arreglo un celular android?",
                "como arreglo un celular android"
            ),
            queryOf("haz una nota sobre Ranas", "Ranas"),
            queryOf(
                "crea una nota sobre el origen de las especies",
                "el origen de las especies"
            ),
            queryOf("investiga sobre la fotosíntesis", "la fotosintesis"),
            queryOf("crea una nota sobre ranas", "ranas venenosas de Costa Rica"),
            queryOf("crea una nota sobre ranas", "")
        )

        assertEquals(
            listOf(
                "como arreglo un celular android",
                "Ranas",
                "el origen de las especies",
                "la fotosintesis",
                null,
                null
            ),
            queries
        )
    }
}
