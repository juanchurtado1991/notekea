package app.notekea.chat.domain.frame

import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The notes and entries the frame's model is shown are found by the code, with no word list about what the task means;
 * the model only says which it means.
 */
class FrameCandidatesTest {
    private val notes = listOf(
        "Home/Budget.md",
        "Work/Budget.md",
        "Recipes/Arepas.md",
        "People/Ana Ruiz.md",
        "People/Ana Torres.md",
        "Health/Dentist.md"
    ).map { entry(it) }

    private fun pathsOf(
        task: String,
        found: List<String> = emptyList(),
        first: List<String> = emptyList()
    ) = FrameCandidates
        .pathsOf(
            task = task,
            notes = notes,
            found = found.map { RelativePath(it) },
            first = first.map { RelativePath(it) }
        ).map { it.value }

    // The 12B's blind pool, seed 10, 2026-11-28: asked between Personal/Mantenimiento and Taller/Mantenimiento, no
    // one could tell which was the van's.
    @Test
    fun `a note is offered with its title when the title says what its name does not`() {
        fun option(path: String, title: String) = FrameCandidates.optionOf(
            FrameCandidates.Candidate(
                RelativePath(path),
                "",
                emptyList(),
                title = title
            )
        )

        assertEquals(
            listOf("Taller/Mantenimiento (Mantenimiento de máquinas)", "Personal/Mantenimiento"),
            listOf(
                option("Taller/Mantenimiento.md", "# Mantenimiento de máquinas"),
                option("Personal/Mantenimiento.md", "# Mantenimiento")
            )
        )
    }

    // The 12B's blind pool, seed 12, 2026-11-29: "add to Callum's note … office hours" named a dozen notes by office
    // and hours, and the second Callum was cut from the ten shown.
    @Test
    fun `the notes a name the task writes names are shown before those a common word names`() {
        val hours = (1..12).map { "Teaching/Office hours week $it.md" }
        val people = listOf("People/Callum Baird.md", "People/Callum Reid.md")

        val shown = FrameCandidates
            .pathsOf(
                task = "add to Callum's note that he came to office hours today",
                notes = (hours + people).map { entry(it) },
                found = emptyList(),
                first = emptyList()
            ).map { it.value }

        assertEquals(
            true,
            shown.containsAll(people)
        )
    }

    // Cut at 140 characters, two such lines were one entry, and the line chosen was found in the note by no change.
    @Test
    fun `a long line is an entry whole, and apart from one that starts alike`() {
        val note = RelativePath("Home/Repairs.md")
        val start = "- Ask the plumber about ${"the pipe under the kitchen sink, ".repeat(5)}"
        val lines = listOf("${start}on Monday", "${start}on Friday")

        assertEquals(
            lines,
            FrameCandidates
                .of("the plumber", listOf(note), mapOf(note to lines.joinToString("\n")))
                .single()
                .entries
                .map { it.line }
        )
    }

    @Test
    fun `notes named by a word of the task are shown with every note of the same name`() {
        assertEquals(
            listOf(
                listOf("Home/Budget.md", "Work/Budget.md"),
                listOf("People/Ana Ruiz.md", "People/Ana Torres.md")
            ),
            listOf(
                pathsOf("what's left in the budgets?"),
                pathsOf("what is Ana's phone?")
            )
        )
    }

    @Test
    fun `the memory's notes come first, then the named ones, then those the search found, and a namesake follows`() {
        assertEquals(
            listOf("Health/Dentist.md", "Recipes/Arepas.md", "Home/Budget.md", "Work/Budget.md"),
            pathsOf(
                "move my appointment",
                listOf("Recipes/Arepas.md", "Home/Budget.md"),
                listOf("Health/Dentist.md")
            )
        )
    }

    @Test
    fun `of the notes named, those a name of the task names come first, each order kept as the vault's`() {
        val paths = listOf(
            "Teaching/Office hours.md",
            "People/Callum Baird.md",
            "Recipes/Arepas.md",
            "Archive/Callum Baird.md",
            "Health/Dentist.md"
        )

        val shown = FrameCandidates
            .pathsOf(
                task = "add to Callum's note about office hours",
                notes = paths.map { entry(it) },
                found = listOf(RelativePath("Recipes/Arepas.md")),
                first = listOf(RelativePath("Health/Dentist.md"))
            ).map { it.value }

        assertEquals(
            listOf(
                "Health/Dentist.md",
                "People/Callum Baird.md",
                "Archive/Callum Baird.md",
                "Teaching/Office hours.md",
                "Recipes/Arepas.md"
            ),
            shown
        )
    }
}
