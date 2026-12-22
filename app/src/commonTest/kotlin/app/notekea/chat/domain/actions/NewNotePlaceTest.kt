package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** Where a note the chat creates goes, never silently at the root. */
class NewNotePlaceTest {
    private val notes = listOf(
        entry("Inbox.md"),
        entry("Projects/Launch/Plan.md"),
        entry("Recipes/Arepas.md")
    )

    @Test
    fun `the folders offered are the root and every folder that holds a note`() {
        assertEquals(
            listOf("", "Projects", "Projects/Launch", "Recipes"),
            NewNotePlace.foldersOf(notes = notes).map { it.value }
        )
    }

    @Test
    fun `several notes made in one folder can be placed together, notes in different folders cannot`() {
        fun step(vararg paths: String) = ActionStep(
            ActionKind.CREATE_NOTE,
            title = "Topics",
            content = paths.map { NoteDraft(RelativePath(it), "# $it") }
        )

        val together = step("Journal/Yukon.md", "Journal/Shadow.md")
        val apart = step("Journal/Yukon.md", "Work/Shadow.md")
        val placed = NewNotePlace.placed(together, RelativePath("Work"))

        assertEquals(
            listOf("true", "false", "Work/Yukon.md", "Work/Shadow.md"),
            listOf(
                NewNotePlace.isChosenFor(together).toString(),
                NewNotePlace.isChosenFor(apart).toString()
            ) + placed.content.map { it.path.value }
        )
    }

    // The developer's smoke of 2026-12-14, again: notes by topic of an attachment went to the open Journal folder, and
    // their card never asked where (only create_note and write_note had the choice).
    @Test
    fun `notes made by topic from a text are placed together, as other new notes`() {
        val step = ActionStep(
            ActionKind.NOTES_FROM_TEXT,
            // The step's folder may not be the notes' (the smoke of 2026-12-14 left "contrato/Kmp"): the index is
            // known by its own path.
            folder = RelativePath("Kmp"),
            content = listOf("Journal/Journal.md", "Journal/Pagos.md").map {
                val path = RelativePath(it)
                NoteDraft(path, "# ${path.nameWithoutExtension}\n")
            }
        )

        val placed = NewNotePlace.placed(step, RelativePath("Contracts"))

        assertEquals(
            listOf("true", "Contracts/Contracts.md", "# Contracts\n", "Contracts/Pagos.md", "# Pagos\n"),
            listOf(NewNotePlace.isChosenFor(step).toString()) +
                placed.content.flatMap { listOf(it.path.value, it.text) }
        )
    }

    @Test
    fun `a folder that holds no note, only a chart or nothing, is offered too`() {
        val known = listOf(RelativePath.ROOT, RelativePath("Summaries"), RelativePath("Recipes"))

        assertEquals(
            listOf("", "Projects", "Projects/Launch", "Recipes", "Summaries"),
            NewNotePlace.foldersOf(notes = notes, known = known).map { it.value }
        )
    }

    @Test
    fun `a note placed elsewhere is written there, under the same name`() {
        val step = ActionStep(
            ActionKind.WRITE_FROM_NOTES,
            title = "Summary",
            content = listOf(
                NoteDraft(RelativePath("Summary.md"), "# Summary")
            )
        )

        val placed = NewNotePlace.placed(step, RelativePath("Recipes"))

        assertEquals(
            listOf("", "Recipes", "Recipes/Summary.md"),
            listOf(
                NewNotePlace.of(step).value,
                NewNotePlace.of(placed).value,
                placed.content
                    .single()
                    .path.value
            )
        )
    }

    @Test
    fun `a new note with no folder asked for goes beside the open note, not to the root`() {
        val checked = CheckPlanUseCase()(
            listOf(
                PlannedStep(
                    ActionKind.CREATE_NOTE,
                    mapOf(ActionField.TITLE to "Ideas")
                )
            ),
            notes,
            RelativePath("Recipes/Arepas.md")
        )

        assertEquals(
            "Recipes",
            (checked as Outcome.Success)
                .value
                .single()
                .folder
                ?.value
        )
    }

    // The fourth review of 2026-12-20: the index was retitled by replacing "# Journal\n" anywhere, so a
    // "## Journal" heading lost its level; only the first-level title is retitled now.
    @Test
    fun `an index placed elsewhere is retitled at its title only`() {
        val step = ActionStep(
            ActionKind.NOTES_FROM_TEXT,
            content = listOf(
                NoteDraft(
                    RelativePath("Journal/Journal.md"),
                    "## Journal\nNotes\n# Journal\nEnd"
                )
            )
        )

        assertEquals(
            "## Journal\nNotes\n# Contracts\nEnd",
            NewNotePlace
                .placed(step, RelativePath("Contracts"))
                .content
                .single()
                .text
        )
    }

    @Test
    fun `the steps that change or link to a note placed elsewhere follow it there`() {
        val home = RelativePath("Home.md")
        val summary = RelativePath("Summary.md")

        val steps = listOf(
            ActionStep(ActionKind.CREATE_NOTE, title = "Summary"),
            ActionStep(ActionKind.ADD_TAG, listOf(summary), tag = "work"),
            ActionStep(ActionKind.LINK_NOTES, listOf(home), target = summary)
        )

        val placed = NewNotePlace.placed(steps, 0, RelativePath("Recipes"))
        val there = RelativePath("Recipes/Summary.md")

        assertEquals(
            listOf<Any?>(RelativePath("Recipes"), listOf(there), listOf(home), there),
            listOf(placed[0].folder, placed[1].notes, placed[2].notes, placed[2].target)
        )
    }

    @Test
    fun `a new note placed elsewhere is followed where the plan renames and moves it`() {
        val steps = listOf(
            ActionStep(ActionKind.CREATE_NOTE, title = "Summary"),
            ActionStep(ActionKind.RENAME, listOf(RelativePath("Summary.md")), title = "Report"),
            ActionStep(ActionKind.ADD_TAG, listOf(RelativePath("Report.md")), tag = "work"),
            ActionStep(ActionKind.MOVE, listOf(RelativePath("Report.md")), target = RelativePath("Archive")),
            ActionStep(ActionKind.BOOKMARK, listOf(RelativePath("Archive/Report.md")))
        )

        assertEquals(
            listOf("Recipes/Summary.md", "Recipes/Report.md", "Recipes/Report.md", "Archive/Report.md"),
            NewNotePlace
                .placed(steps, 0, RelativePath("Recipes"))
                .drop(1)
                .map { it.notes.single().value }
        )
    }
}
