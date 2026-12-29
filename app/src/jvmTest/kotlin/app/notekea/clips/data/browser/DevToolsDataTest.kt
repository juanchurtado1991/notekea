package app.notekea.clips.data.browser

import kotlin.test.Test
import kotlin.test.assertEquals

/** What the browser and the app tell each other, whole in any language. */
class DevToolsDataTest {
    @Test
    fun `a text with accents and escapes is read as it is, by member and inside another`() {
        val said = DevToolsData.of(
            """{"id":7,"ok":true,"result":{"value":"Größe \"L\"\n日本語 \u00e9\\"},"all":[{"n":"ñ\t1"},{"n":"2"}]}"""
        )

        assertEquals(
            listOf<Any?>(7, true, "Größe \"L\"\n日本語 é\\", listOf("ñ\t1", "2"), null, false),
            listOf(
                said.number("id"),
                said.isTrue("ok"),
                said.data("result").text("value"),
                said.list("all").map { it.text("n") },
                said.text("missing"),
                said.has("missing")
            )
        )
    }

    @Test
    fun `what is written is read back the same`() {
        val text = "Straße \"ä\"\n\\ 日本"
        val members = mapOf("t" to text, "n" to 3, "b" to true, "o" to mapOf("t" to text), "l" to listOf(text, 1))
        val read = DevToolsData.of(DevToolsData.written(members))

        assertEquals(
            listOf<Any?>(text, 3, true, text, true),
            listOf(read.text("t"), read.number("n"), read.isTrue("b"), read.data("o").text("t"), read.has("l"))
        )
    }
}
