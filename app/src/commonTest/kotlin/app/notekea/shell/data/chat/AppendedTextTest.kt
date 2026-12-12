package app.notekea.shell.data.chat

import kotlin.test.Test
import kotlin.test.assertEquals

/** "agenda: go over the inspector panel" wrote a second "## Agenda" under a meeting note's own (held-out 20). */
class AppendedTextTest {
    private val meeting = """
        # Meeting with Marta

        ## Agenda

        -

        ## Decisions

        -
    """.trimIndent() + "\n"

    @Test
    fun `a part headed as a section of the note goes at its end, in the empty item a template left`() {
        assertEquals(
            expected = """
                # Meeting with Marta

                ## Agenda

                - Go over the inspector panel

                ## Decisions

                -
            """.trimIndent() + "\n",
            actual = AppendedText.of(
                before = meeting,
                added = "## Agenda\n- Go over the inspector panel"
            )
        )
    }

    @Test
    fun `a part under a heading the note lacks, and text with none, go at the note's end`() {
        val added = listOf(
            "## Agenda\n- Go over the inspector panel\n\n## Risks\n- Late",
            "Bring the mockups."
        )

        assertEquals(
            expected = listOf(
                """
                    # Meeting with Marta

                    ## Agenda

                    - Go over the inspector panel

                    ## Decisions

                    -

                    ## Risks
                    - Late
                """.trimIndent() + "\n",
                meeting.trimEnd() + "\n\nBring the mockups.\n"
            ),
            actual = added.map { AppendedText.of(before = meeting, added = it) }
        )
    }

    // The review of 2026-12-12: a "#" line in code is no heading, in the note or in what is added; a subheading
    // stays under its heading; "## C#" is not "## C"; the first section of a title wins; CRLF and frontmatter kept.
    @Test
    fun `code, subheadings, closing marks, repeated titles, line endings and frontmatter are kept apart`() {
        val cases = listOf(
            "## Setup\n${FENCE}bash\n# install\nnpm i\n${FENCE}\n\n## Agenda\n-\n" to "## Setup\n- run it",
            "## Setup\n\n## Agenda\n-\n" to "## Setup\n${FENCE}bash\n# install\n$FENCE",
            "## Week 49\n### Notes\n- a\n" to "## Week 50\n### Notes\n- x",
            "## Agenda\n- a\n\n## Decisions\n- b\n" to "## Agenda\n### Demo\n- y",
            "## C#\n- a\n\n## C\n- b\n" to "## C\n- c",
            "## Agenda\n- a\n\n## Agenda\n- b\n" to "## Agenda\n- c",
            "---\r\ndate: 1\r\n---\r\n## Agenda\r\n-\r\n" to "## Agenda\n- c",
            "## Agenda\r\n-\r\n" to "## Agenda\n- c",
            "## Agenda\n${FENCE}\n-\n" to "## Agenda\n- c"
        )

        assertEquals(
            expected = listOf(
                "## Setup\n${FENCE}bash\n# install\nnpm i\n${FENCE}\n\n- run it\n\n## Agenda\n-\n",
                "## Setup\n\n${FENCE}bash\n# install\n${FENCE}\n\n## Agenda\n-\n",
                "## Week 49\n### Notes\n- a\n\n## Week 50\n### Notes\n- x\n",
                "## Agenda\n- a\n\n### Demo\n- y\n\n## Decisions\n- b\n",
                "## C#\n- a\n\n## C\n- b\n- c\n",
                "## Agenda\n- a\n- c\n\n## Agenda\n- b\n",
                "---\r\ndate: 1\r\n---\r\n## Agenda\r\n\r\n- c\r\n",
                "## Agenda\r\n\r\n- c\r\n",
                "## Agenda\n${FENCE}\n-\n${FENCE}\n\n- c\n"
            ),
            actual = cases.map { (note, added) -> AppendedText.of(before = note, added = added) }
        )
    }

    private companion object {
        const val FENCE = "```"
    }
}
