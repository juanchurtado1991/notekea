package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

/** An answer names its notes, never the results of the tools they were read in (the practice of 2026-12-15). */
class ToolTracesTest {
    @Test
    fun `a result cited is its note's name, and a listing's is left out`() {
        val answers = listOf(
            "James Clear wrote it, according to the note `read \"Atomic Habits\" (13 words)`.",
            "1. **Dune** (nota: `find_notes books rated 5`)",
            "**Book the flights** (due 2026-11-20) (show_tasks)",
            "1. **Find a flat** (no date) from `show_tasks`",
            "I read \"Dune\" (the note) twice."
        )

        assertEquals(
            expected = listOf(
                "James Clear wrote it, according to the note Atomic Habits.",
                "1. **Dune**",
                "**Book the flights** (due 2026-11-20)",
                "1. **Find a flat** (no date)",
                answers.last()
            ),
            actual = answers.map { ToolTraces.without(answer = it) }
        )
    }

    // The suite's web 3 and a practice (2026-12-16) told the person the call itself, over the card.
    @Test
    fun `a change's call written as its summary says nothing, words about the change stay`() {
        val said = listOf(
            "create_note(title=\"Trains\", folder=\"Projects\")",
            "set_property: Books/Dune, year, 2021",
            "The note is created in Projects."
        ).map { ToolTraces.ofChange(summary = it) }

        assertEquals(
            expected = listOf("", "", "The note is created in Projects."),
            actual = said
        )
    }
}
