package app.notekea.feature.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

class ToolTracesTest {
    @Test
    fun `a result cited is its note's name, and a listing's is left out`() {
        val answers = listOf(
            "James Clear wrote it, according to the note `read \"Atomic Habits\" (13 words)`.",
            "1. **Dune** (nota: `find \"books rated 5\"`)",
            "**Book the flights** (due 2026-11-20) (tasks \"open\")",
            "1. **Find a flat** (no date) from `tasks \"open\"`",
            "I read \"Dune\" (the note) twice.",
            "Your chores (tasks) are in `tasks`, and `find . -name` lists files."
        )

        assertEquals(
            listOf(
                "James Clear wrote it, according to the note Atomic Habits.",
                "1. **Dune**",
                "**Book the flights** (due 2026-11-20)",
                "1. **Find a flat** (no date)",
                answers[4],
                answers[5]
            ),
            answers.map { ToolTraces.without(it) }
        )
    }

    @Test
    fun `a digest cited is its note's name, said once where every line cites the same one`() {
        val answers = listOf(
            "It is in June (Digest \"Plan\").\n* Ana brings chairs (Digest \"Plan\"). Luis cooks (`digest \"Plan\"`).",
            "Ana cooks (digest \"Plan\" (10 parts read)). Luis sings (outline \"Songs\"). Eva rests (digest \"Plan\").",
            "The magazine is the digest \"Plan\" (in print)."
        )

        assertEquals(
            listOf(
                "It is in June (Plan).\n* Ana brings chairs. Luis cooks.",
                "Ana cooks (Plan). Luis sings (Songs). Eva rests (Plan).",
                answers[2]
            ),
            answers.map { ToolTraces.without(it) }
        )
    }

    @Test
    fun `a listing cited in another language than the app's is left out too`() {
        val answers = listOf(
            "1. **Dune** (Notiz: `find \"books rated 5\"`)",
            "1. **Wohnung finden** (kein Datum) aus `tasks \"open\"`"
        )

        assertEquals(
            listOf("1. **Dune**", "1. **Wohnung finden** (kein Datum)"),
            answers.map { ToolTraces.without(it) }
        )
    }

    @Test
    fun `a file, a folder or a word of the person's called tasks stays in the answer`() {
        val answers = listOf(
            "The list is in `tasks.md`",
            "They are kept in `tasks/Home`",
            "It is tagged with `tasks`",
            "These are your chores (tasks)"
        )

        assertEquals(answers, answers.map { ToolTraces.without(it) })
    }

    @Test
    fun `a change's call written as its summary says nothing, words about the change stay`() {
        val said = listOf(
            "create_note(title=\"Trains\", folder=\"Projects\")",
            "set_property: Books/Dune, year, 2021",
            "append(note=\"Dune\", text=\"Read it\")",
            "link: Dune and Arrakis, each to the other.",
            "The note is created in Projects."
        ).map { ToolTraces.ofChange(it) }

        assertEquals(
            listOf("", "", "", "link: Dune and Arrakis, each to the other.", "The note is created in Projects."),
            said
        )
    }
}
