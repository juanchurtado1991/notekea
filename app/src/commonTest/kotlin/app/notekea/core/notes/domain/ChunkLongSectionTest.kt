package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.ChunkSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A section larger than the maximum: split between its paragraphs, code blocks kept whole, each
 * chunk after the first starting with the previous one's last sentence, none larger than the maximum.
 */
class ChunkLongSectionTest {
    private val chunkNote = ChunkNoteUseCase(NoteSections(OutlineFinder()))

    @Test
    fun `a long section is split between its paragraphs, each chunk starting with the last sentence before it`() {
        val paragraphs = (1..6).map { paragraph(it) }

        val text = "# Long\n" + paragraphs.joinToString("\n\n")

        val chunks = chunkNote(NOTE, text)

        assertTrue(
            chunks.size > 1,
            "${chunks.size} chunks"
        )

        assertTrue(
            chunks.all {
                it.tokens <= ChunkSize.MAX && it.headingPath == listOf("Long")
            }
        )

        chunks.zipWithNext().forEach { (previous, next) ->
            val lastSentence = previous.text.substringAfterLast(". ").trim()

            assertTrue(
                next.text.startsWith(lastSentence),
                next.text.take(80)
            )
        }
    }

    // Audit: a table row of 201 short words, under 600 characters, sent the cut past its end, and the whole run died.
    @Test
    fun `a line of many short words shorter than a forced cut is split inside it`() {
        val row = "| " + List(size = 201) { "a" }.joinToString(" ")
        val text = "# Wide\n\n$row\n$row\n"

        val chunks = chunkNote(NOTE, text)

        assertTrue(
            chunks.all { it.tokens <= ChunkSize.MAX },
            chunks.map { it.tokens }.toString()
        )

        assertTrue(chunks.size > 1 && chunks.last().text.endsWith("a"))
    }

    // Audit: the first piece of a forced cut was never checked, so 600 characters of short words stayed over the
    // maximum.
    @Test
    fun `a long line of short words is cut into pieces that all fit the maximum`() {
        val text = "# Wide\n" + List(size = 1_000) { "a" }.joinToString(" ")

        val chunks = chunkNote(NOTE, text)

        assertTrue(
            chunks.all { it.tokens <= ChunkSize.MAX },
            chunks.map { it.tokens }.toString()
        )
    }

    // Found on smoke-data with the multilingual model's token count: a paragraph just under the maximum, after another,
    // went over it once the previous chunk's last sentence was added in front of it.
    @Test
    fun `the previous chunk's last sentence is added only while the chunk still fits the maximum`() {
        val nearlyFull = (1..17)
            .joinToString(" ") { "Long paragraph sentence $it has words in it." }

        val text = "# Long\n${paragraph(1)}\n\n$nearlyFull"

        val chunks = chunkNote(NOTE, text)

        assertEquals(2, chunks.size)

        assertTrue(
            chunks.all { it.tokens <= ChunkSize.MAX },
            chunks.map { it.tokens }.toString()
        )
    }

    @Test
    fun `a code block that fits is never split, even across its blank lines`() {
        val code = "```kotlin\n" +
            List(size = 20) { "val line$it = $it\n\nprintln(line$it)" }.joinToString("\n") +
            "\n```"

        val text = "# Code\n${paragraph(1)}\n\n$code\n\n${paragraph(2)}"

        val chunks = chunkNote(NOTE, text)

        assertEquals(
            1,
            chunks.count {
                code in it.text
            },
            chunks.joinToString { it.text.take(30) }
        )
    }

    @Test
    fun `a code block larger than the maximum is split between its lines`() {
        val code = "```\n" + List(size = 400) { "line $it of the code" }.joinToString("\n") +
            "\n```"

        val chunks = chunkNote(NOTE, "# Code\n$code")

        assertTrue(chunks.size > 1)

        assertTrue(
            chunks.all { it.tokens <= ChunkSize.MAX }
        )

        assertTrue(
            chunks.all { chunk ->
                chunk.text.lines().all { it.matches(CODE_LINE) }
            }
        )
    }

    @Test
    fun `a sentence without an end larger than the maximum is cut at spaces`() {
        val text = "# Run-on\n" + List(size = 900) { "word" }.joinToString(" ")

        val chunks = chunkNote(NOTE, text)

        assertTrue(chunks.size > 1)

        assertTrue(
            chunks.all { it.tokens <= ChunkSize.MAX }
        )

        assertTrue(
            chunks.all { chunk ->
                chunk
                    .text
                    .split(" ")
                    .all {
                        it == "word" ||
                            it == "#" ||
                            it == "Run-on\nword"
                    }
            }
        )
    }

    private companion object {
        val NOTE = RelativePath("Notes/Long.md")
        val CODE_LINE = Regex("```|# Code|line \\d+ of the code")

        /** A paragraph of about 130 tokens: ten sentences numbered after [number]. */
        fun paragraph(number: Int): String = (1..10).joinToString(" ") {
            "Paragraph $number sentence $it has some words in it."
        }
    }
}
