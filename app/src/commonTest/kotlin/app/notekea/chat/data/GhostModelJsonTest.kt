package app.notekea.chat.data

import app.notekea.chat.domain.tools.ToolCall
import kotlin.test.Test
import kotlin.test.assertEquals

/** The loop's replies as the model writes them under a schema, and the texts a schema names. */
class GhostModelJsonTest {
    private val json = GhostModelJson()

    @Test
    fun `a call is read from the model's JSON, lists a line an item, escapes undone, and what is no call is none`() {
        assertEquals(
            listOf(
                ToolCall(
                    "plan",
                    mapOf("steps" to "Read \"A\"\nWrite it", "n" to "3")
                ),
                ToolCall(
                    "answer",
                    mapOf("text" to "Línea uno\nlínea dos é")
                ),
                null,
                null
            ),
            listOf(
                """{"tool": "plan", "steps": ["Read \"A\"", "Write it"], "n": 3}""",
                """{"tool":"answer","text":"Línea uno\nlínea dos é"}""",
                """{"text":"no tool named"}""",
                "not json"
            ).map { reply ->
                json
                    .fields(reply)
                    ?.let { ToolCall.of(it) }
            }
        )
    }

    @Test
    fun `a value that is no text is kept as written, and a list's too`() {
        assertEquals(
            mapOf("n" to "2.5", "done" to "true", "none" to "null", "mixed" to "a\n7\nfalse", "empty" to ""),
            json.fields(
                """{"n": 2.5, "done": true, "none": null, "mixed": ["a", 7, false], "empty": []}"""
            )
        )
    }

    @Test
    fun `escapes are undone, a unicode one as well`() {
        assertEquals(
            mapOf("text" to "a\tb \\ / é \"q\""),
            json.fields("""{"text": "a\tb \\ \/ é \"q\""}""")
        )
    }

    @Test
    fun `what is written around the object is left out`() {
        assertEquals(
            listOf(mapOf("pick" to "N1"), mapOf("pick" to "N1")),
            listOf("Here it is:\n{\"pick\": \"N1\"}", "{\"pick\": \"N1\"}\n\nDone.").map {
                json.fields(it)
            }
        )
    }

    @Test
    fun `a reply cut short is no reply`() {
        assertEquals(
            listOf(null, null, null, null),
            listOf(
                """{"tool": "answer", "text": "cut in the mid""",
                """{"tool": "answer", "text": "whole" """,
                """{"tool": "plan", "steps": ["one", "tw""",
                """{"tool": """
            ).map { json.fields(it) }
        )
    }

    @Test
    fun `a text is quoted with its escapes`() {
        assertEquals(
            listOf("\"plain\"", "\"Sam's \\\"best\\\" way\\\\\"", "\"two\\nlines\""),
            listOf("plain", "Sam's \"best\" way\\", "two\nlines").map {
                json.quoted(it)
            }
        )
    }
}
