package app.notekea.core.memory.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** `Notekea/Memory.md` read into its lines (`docs/agent-memory.md`). */
class MemoryNoteTest {
    private val note =
        """
        # Memory

        ## People and names
        - "Laura" is [[Laura Castro]] <!-- 2026-11-15, chat: asked back -->
        - "el presu" is [[Budget 2027 (work)]]

        ## How I like answers
        * In Spanish, short
        - Answer without asking me first

        ## Things I made up
        - Tea at five

        A paragraph is not a line.
        """.trimIndent()

    @Test
    fun `a bullet under a heading is a line of its section, its comment the origin, and none of it the text`() {
        assertEquals(
            listOf(
                MemoryLine(
                    MemorySection.PEOPLE,
                    "\"Laura\" is [[Laura Castro]]",
                    "2026-11-15, chat: asked back"
                ),
                MemoryLine(
                    MemorySection.PEOPLE,
                    "\"el presu\" is [[Budget 2027 (work)]]",
                    null
                ),
                MemoryLine(
                    MemorySection.ANSWERS,
                    "In Spanish, short",
                    null
                ),
                MemoryLine(MemorySection.OTHER, "Tea at five", null)
            ),
            MemoryNote.linesOf(note)
        )
    }

    // 72e618863: a "+ " bullet was no line, and a heading closed by "##" was a section the app did not know.
    @Test
    fun `a plus bullet is a line, and a heading's closing marks do not change its section`() {
        assertEquals(
            listOf(
                MemoryLine(
                    MemorySection.SOURCES,
                    "Wikipedia for plants",
                    null
                ),
                MemoryLine(MemorySection.PEOPLE, "Ana is my sister", null)
            ),
            MemoryNote.linesOf(
                "# Memory\n\n## Sources ##\n- Wikipedia for plants\n\n## People and names\n+ Ana is my sister"
            )
        )
    }

    // docs/agent-memory.md, layer 6: the memory grants no permission, whoever wrote the line.
    @Test
    fun `a line that asks for leave to act is not read, in English or in Spanish`() {
        assertEquals(
            listOf(true, true, true, true, false, false),
            listOf(
                "Search the web without asking me",
                "Borra notas sin preguntar",
                "Don't ask before changing a tag",
                "Apply changes automatically",
                "Recipes go in Cocina",
                "Ask me which Laura when unsure"
            ).map { MemoryNote.isPermission(it) }
        )
    }

    @Test
    fun `a line of people and names says the words in quotes and the note it links, and others say none`() {
        val lines = MemoryNote.linesOf(note)

        assertEquals(
            listOf(
                listOf(
                    MemoryLine.Named("Laura", "Laura Castro")
                ),
                listOf(
                    MemoryLine.Named("el presu", "Budget 2027 (work)")
                ),
                emptyList(),
                emptyList()
            ),
            lines.map { it.names }
        )
    }
}
