package app.notekea.chat.domain.loop.frame

import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The notes and entries the frame's model is shown (`docs/agent-frame.md`): found by the code, with no word list
 * about what the task means; the model only says which of them it means.
 */
class FrameCandidatesTest {
    private val notes = listOf(
        "Home/Budget.md",
        "Work/Budget.md",
        "Recipes/Arepas.md",
        "People/Ana Ruiz.md",
        "People/Ana Torres.md",
        "Health/Dentist.md"
    ).map { entry(path = it) }

    private fun pathsOf(
        task: String,
        found: List<String> = emptyList(),
        first: List<String> = emptyList()
    ) = FrameCandidates
        .pathsOf(
            task = task,
            notes = notes,
            found = found.map { RelativePath(value = it) },
            first = first.map { RelativePath(value = it) }
        )
        .map { it.value }

    // The 12B's blind pool, seed 10, 2026-11-28: asked between Personal/Mantenimiento and Taller/Mantenimiento, no
    // one could tell which was the van's.
    @Test
    fun `a note is offered with its title when the title says what its name does not`() {
        fun option(path: String, title: String) = FrameCandidates.optionOf(
            candidate = FrameCandidates.Candidate(
                path = RelativePath(value = path),
                gist = "",
                entries = emptyList(),
                title = title
            )
        )

        assertEquals(
            expected = listOf("Taller/Mantenimiento (Mantenimiento de máquinas)", "Personal/Mantenimiento"),
            actual = listOf(
                option(path = "Taller/Mantenimiento.md", title = "# Mantenimiento de máquinas"),
                option(path = "Personal/Mantenimiento.md", title = "# Mantenimiento")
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
                notes = (hours + people).map { entry(path = it) },
                found = emptyList(),
                first = emptyList()
            )
            .map { it.value }

        assertEquals(
            expected = true,
            actual = shown.containsAll(elements = people)
        )
    }

    // The 12B's blind pool, seed 13, 2026-11-29: "change B-05 severity to high" showed B-01 and B-07, which write
    // high, and never B-05.
    @Test
    fun `an entry that writes a code of the task is shown first`() {
        val tracker = listOf(
            "| ID | Bug | Severity |",
            "|---|---|---|",
            "| B-01 | Player clips through the stairs | high |",
            "| B-05 | Menu freezes on resume | medium |",
            "| B-07 | Text overflows the boxes | high |"
        ).joinToString(separator = "\n")

        assertEquals(
            expected = "| B-05 | Menu freezes on resume | medium |",
            actual = FrameCandidates.entriesOf(
                task = "change B-05 severity to high",
                entries = NoteEntries.of(text = tracker)
            ).first()
        )
    }

    @Test
    fun `a candidate holds the keys of its frontmatter, as the index read them`() {
        val ticket = RelativePath(value = "Tickets/T-1052.md")

        val shown = FrameCandidates.of(
            task = "set the status",
            paths = listOf(ticket),
            texts = mapOf(ticket to "# T-1052\n"),
            keys = mapOf(ticket to listOf("status", "ticket"))
        )

        assertEquals(
            expected = setOf("status", "ticket"),
            actual = shown.single().properties
        )
    }

    @Test
    fun `notes named by a word of the task are shown with every note of the same name`() {
        assertEquals(
            expected = listOf(
                listOf("Home/Budget.md", "Work/Budget.md"),
                listOf("People/Ana Ruiz.md", "People/Ana Torres.md")
            ),
            actual = listOf(
                pathsOf(task = "what's left in the budgets?"),
                pathsOf(task = "what is Ana's phone?")
            )
        )
    }

    @Test
    fun `the memory's notes come first, then the named ones, then those the search found, and a namesake follows`() {
        assertEquals(
            expected = listOf("Health/Dentist.md", "Recipes/Arepas.md", "Home/Budget.md", "Work/Budget.md"),
            actual = pathsOf(
                task = "move my appointment",
                found = listOf("Recipes/Arepas.md", "Home/Budget.md"),
                first = listOf("Health/Dentist.md")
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
                notes = paths.map { entry(path = it) },
                found = listOf(RelativePath(value = "Recipes/Arepas.md")),
                first = listOf(RelativePath(value = "Health/Dentist.md"))
            )
            .map { it.value }

        assertEquals(
            expected = listOf(
                "Health/Dentist.md",
                "People/Callum Baird.md",
                "Archive/Callum Baird.md",
                "Teaching/Office hours.md",
                "Recipes/Arepas.md"
            ),
            actual = shown
        )
    }

    @Test
    fun `entries are the list lines a task word touches, or every line under a heading it touches`() {
        val text = """
            # Dentist
            Dr. Paz, Calle 4.

            ## Appointments
            - 2026-12-01 10:00 cleaning
            - 2026-12-09 16:30 filling

            ## Bills
            | Date | Paid |
            |---|---|
            | 2026-10-02 | 40 |
            - insurance card renewed
        """.trimIndent()

        assertEquals(
            expected = listOf(
                listOf("- 2026-12-01 10:00 cleaning", "- 2026-12-09 16:30 filling"),
                listOf("| 2026-10-02 | 40 |", "- insurance card renewed")
            ),
            actual = listOf(
                FrameCandidates.entriesOf(
                    task = "change the appointment to 11:00",
                    entries = NoteEntries.of(text = text)
                ),
                FrameCandidates.entriesOf(
                    task = "which bills did I pay?",
                    entries = NoteEntries.of(text = text)
                )
            )
        )
    }

    // The frame alone, 2026-11-18: "my physio appointment" touched one session of two, which settled it.
    @Test
    fun `fewer than two entries touched shows every entry, for the model to mark`() {
        val text = """
            # Physio
            ## Sessions
            - 2026-11-13 07:30 strength progression
            - 2026-11-20 07:30 physio review
        """.trimIndent()

        assertEquals(
            expected = listOf("- 2026-11-13 07:30 strength progression", "- 2026-11-20 07:30 physio review"),
            actual = FrameCandidates.entriesOf(
                task = "move my physio appointment to 8:00",
                entries = NoteEntries.of(text = text)
            )
        )
    }

    // The frame alone, 2026-11-24: "| Bill | Amount | Paid |" was marked as the water bill to mark paid.
    @Test
    fun `a table's heading row and its rule are no entries`() {
        val text = """
            | Bill | Amount | Paid |
            |---|---|---|
            | Water bill | 30 | no |
            | Power bill | 50 | no |
        """.trimIndent()

        assertEquals(
            expected = listOf("| Water bill | 30 | no |", "| Power bill | 50 | no |"),
            actual = FrameCandidates.entriesOf(
                task = "mark the bill as paid",
                entries = NoteEntries.of(text = text)
            )
        )
    }

    // The code review of 2026-11-30: the one row touched, of twenty, was cut by the entries shown.
    @Test
    fun `the one entry touched is shown when the note has more than are shown`() {
        val rows = (1..20).joinToString(separator = "\n") { "- Row $it — low" }
        val text = "# Bugs\n\n$rows\n- B-05 — crash on save — low"

        assertEquals(
            expected = true,
            actual = "- B-05 — crash on save — low" in FrameCandidates.entriesOf(
                task = "change B-05 severity to high",
                entries = NoteEntries.of(text = text)
            )
        )
    }
}
