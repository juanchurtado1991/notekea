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
}
