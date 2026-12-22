package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A note split into chunks: its body only, each chunk exactly its part of the body; short sections
 * join the next ones under the same parent heading, a section that fits is one chunk.
 */
class ChunkNoteUseCaseTest {
    private val chunkNote = ChunkNoteUseCase(NoteSections(OutlineFinder()))

    @Test
    fun `the frontmatter is left out, and short sections join into one chunk with the headings they share`() {
        val text = "---\ntags: [food]\n---\n# Arepas\nCorn dough.\n\n## Dough\nKnead it.\n\n"

        val chunks = chunkNote(NOTE, text)

        val body = "# Arepas\nCorn dough.\n\n## Dough\nKnead it.\n\n"

        assertEquals(
            listOf(
                Triple(
                    listOf("Arepas"),
                    "# Arepas\nCorn dough.\n\n## Dough\nKnead it.",
                    0..39
                )
            ),
            chunks.map { Triple(it.headingPath, it.text, it.range) }
        )

        assertEquals(
            chunks.map { it.text },
            chunks.map { body.substring(it.range) }
        )
    }

    @Test
    fun `a note saved with Windows line breaks has the ranges of the body the editor shows`() {
        val chunks = chunkNote(NOTE, "# One\r\nFirst.\r\n# Two\r\nSecond.\r\n")

        assertEquals(
            listOf(emptyList<String>() to 0..25),
            chunks.map {
                it.headingPath to it.range
            }
        )
    }

    @Test
    fun `an empty note or one with only frontmatter has no chunks`() {
        assertEquals(
            listOf(emptyList(), emptyList()),
            listOf("", "---\ntitle: Empty\n---\n\n").map {
                chunkNote(NOTE, it)
            }
        )
    }

    @Test
    fun `a short section never joins one outside its parent heading`() {
        val text = "# Food\n${words(120)}\n## Arepas\nCorn.\n# Travel\nLisbon."

        assertEquals(
            listOf(listOf("Food"), listOf("Food", "Arepas"), listOf("Travel")),
            chunkNote(note = NOTE, text = text).map { it.headingPath }
        )
    }

    @Test
    fun `sections that fit on their own stay apart, numbered in order`() {
        val text = "# One\n${words(120)}\n# Two\n${words(120)}"

        assertEquals(
            listOf(0 to listOf("One"), 1 to listOf("Two")),
            chunkNote(note = NOTE, text = text).map {
                it.index to it.headingPath
            }
        )
    }

    @Test
    fun `short sections stop joining before they would be larger than the maximum`() {
        val text = "# One\n${words(70)}\n# Two\n${words(100)}"

        assertEquals(
            listOf(listOf("One"), listOf("Two")),
            chunkNote(note = NOTE, text = text).map { it.headingPath }
        )
    }

    private companion object {
        val NOTE = RelativePath("Recipes/Arepas.md")

        /** [count] words of prose, one sentence. */
        fun words(count: Int): String = List(size = count) { "word" }.joinToString(separator = " ") + "."
    }
}
