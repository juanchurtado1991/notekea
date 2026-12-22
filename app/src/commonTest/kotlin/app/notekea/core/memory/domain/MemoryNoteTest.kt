package app.notekea.core.memory.domain

import kotlin.test.Test
import kotlin.test.assertEquals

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
                MemoryLine(
                    MemorySection.ANSWERS,
                    "Answer without asking me first",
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

    // A line that said "automatically" or "sin preguntar" was dropped for a permission, whatever it was about.
    @Test
    fun `a line the person wrote is read whatever its words`() {
        val said = listOf("My backup runs automatically on Sundays", "Mi hija entra sin avisar")

        assertEquals(
            said,
            MemoryNote.linesOf("## About me\n- ${said.joinToString("\n- ")}").map { it.text }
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
                emptyList(),
                emptyList()
            ),
            lines.map { it.names }
        )
    }
}
