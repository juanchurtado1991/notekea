package app.notekea.feature.chat.domain.model

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.feature.chat.data.GhostModelJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ModelFieldsTest {
    private suspend fun fieldsIn(reply: String): Map<String, String>? {
        val engine = FakeLlmEngine().apply { this.reply = { reply } }
        return ModelQuestion.fieldsOf(engine, GhostModelJson(), emptyList(), TOKENS, SCHEMA)
    }

    @Test
    fun `a reply that lacks only its end is read, and one that lacks something asked is not`() = runTest {
        val whole = mapOf("names" to "Ana\nLuis", "holds" to "nothing")

        assertEquals(
            listOf(whole, whole, null, null, null, null),
            listOf(
                """{"names": ["Ana", "Luis"], "holds": "nothing"}""",
                "{\n  \"names\": [\"Ana\", \"Luis\"],\n  \"holds\": \"nothing\"\n   ",
                """{"names": ["Ana", "Luis"], "holds": "noth""",
                """{"names": ["Ana", "Luis"]""",
                """{"names": ["Ana", "Lu""",
                ""
            ).map { fieldsIn(it) }
        )
    }

    private companion object {
        const val TOKENS = 16
        const val SCHEMA =
            """{"type":"object","properties":{"names":{"type":"array"},"holds":{}},"required":["names","holds"]}"""
    }
}
