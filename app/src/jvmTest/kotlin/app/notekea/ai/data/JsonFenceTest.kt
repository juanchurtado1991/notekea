package app.notekea.ai.data

import kotlin.test.Test
import kotlin.test.assertEquals

class JsonFenceTest {
    @Test
    fun `a fenced reply loses its fence, wherever the pieces are cut`() {
        val reply = "```json\n$JSON\n```"

        (1..reply.length).forEach { size ->
            assertEquals(
                JSON,
                read(reply.chunked(size)),
                "pieces of $size"
            )
        }
    }

    @Test
    fun `a fence with no language and blanks around it is taken off too`() {
        assertEquals(
            JSON,
            read(listOf("\n ``", "`\n", JSON, "\n```\n"))
        )
    }

    @Test
    fun `a bare reply passes as it is, with the backticks its text holds`() {
        (1..JSON.length).forEach { size ->
            assertEquals(
                JSON,
                read(JSON.chunked(size)),
                "pieces of $size"
            )
        }
    }

    @Test
    fun `a bare reply streams as it is written, not at its end`() {
        val fence = JsonFence()

        assertEquals(
            "{\"text\":",
            fence.taken("{\"text\":")
        )
    }

    @Test
    fun `a reply cut before its fence closes keeps what was written`() {
        assertEquals(
            "{\"text\": \"cut",
            read(listOf("```json\n{\"text\": \"cut"))
        )
    }

    @Test
    fun `Gemma's empty thought before a fenced reply is taken off with the fence, wherever the pieces are cut`() {
        val reply = "<|channel>thought<channel|>```json\n$JSON\n```"

        (1..reply.length).forEach { size ->
            assertEquals(
                JSON,
                read(reply.chunked(size)),
                "pieces of $size"
            )
        }
    }

    @Test
    fun `a thought with words in it is taken off too, and one never closed is kept as written`() {
        assertEquals(
            listOf(JSON, "<|channel>thought\nThe cards are"),
            listOf(
                read(listOf("<|channel>thought\nFirst the note.", "<channel|>", JSON)),
                read(listOf("<|channel>thought\nThe cards are"))
            )
        )
    }

    private fun read(pieces: List<String>): String {
        val fence = JsonFence()
        return pieces.joinToString(separator = "") { fence.taken(it) } + fence.ended()
    }

    private companion object {
        const val JSON = "{\"tool\": \"answer\", \"text\": \"Run ```kotlin\\nval a = 1\\n``` and `b`\"}"
    }
}
