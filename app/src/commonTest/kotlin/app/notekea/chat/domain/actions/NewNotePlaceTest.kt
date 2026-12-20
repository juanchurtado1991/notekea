package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** Where a note the chat creates goes (the developer's smoke of 2026-11-14: at the root, without a word). */
class NewNotePlaceTest {
    private val notes = listOf(
        entry(path = "Inbox.md"),
        entry(path = "Projects/Launch/Plan.md"),
        entry(path = "Recipes/Arepas.md")
    )

    @Test
    fun `the folders offered are the root and every folder that holds a note`() {
        assertEquals(
            expected = listOf("", "Projects", "Projects/Launch", "Recipes"),
            actual = NewNotePlace.foldersOf(notes = notes).map { it.value }
        )
    }

    @Test
    fun `several notes made in one folder can be placed together, notes in different folders cannot`() {
        fun step(vararg paths: String) = ActionStep(
            kind = ActionKind.CREATE_NOTE,
            title = "Topics",
            content = paths.map { NoteDraft(path = RelativePath(value = it), text = "# $it") }
        )

        val together = step("Journal/Yukon.md", "Journal/Shadow.md")
        val apart = step("Journal/Yukon.md", "Work/Shadow.md")
        val placed = NewNotePlace.placed(step = together, folder = RelativePath(value = "Work"))

        assertEquals(
            expected = listOf("true", "false", "Work/Yukon.md", "Work/Shadow.md"),
            actual = listOf(
                NewNotePlace.isChosenFor(step = together).toString(),
                NewNotePlace.isChosenFor(step = apart).toString()
            ) + placed.content.map { it.path.value }
        )
    }

    // The developer's smoke of 2026-12-14, again: notes by topic of an attachment went to the open Journal folder, and
    // their card never asked where (only create_note and write_note had the choice).
    @Test
    fun `notes made by topic from a text are placed together, as other new notes`() {
        val step = ActionStep(
            kind = ActionKind.NOTES_FROM_TEXT,
            // The step's folder may not be the notes' (the smoke of 2026-12-14 left "contrato/Kmp"): the index is
            // known by its own path.
            folder = RelativePath(value = "Kmp"),
            content = listOf("Journal/Journal.md", "Journal/Pagos.md").map {
                val path = RelativePath(value = it)
                NoteDraft(path = path, text = "# ${path.nameWithoutExtension}\n")
            }
        )

        val placed = NewNotePlace.placed(step = step, folder = RelativePath(value = "Contracts"))

        assertEquals(
            expected = listOf("true", "Contracts/Contracts.md", "# Contracts\n", "Contracts/Pagos.md", "# Pagos\n"),
            actual = listOf(NewNotePlace.isChosenFor(step = step).toString()) +
                placed.content.flatMap { listOf(it.path.value, it.text) }
        )
    }

    @Test
    fun `a folder that holds no note, only a chart or nothing, is offered too`() {
        val known =
            listOf(RelativePath.ROOT, RelativePath(value = "Summaries"), RelativePath(value = "Recipes"))

        assertEquals(
            expected = listOf("", "Projects", "Projects/Launch", "Recipes", "Summaries"),
            actual = NewNotePlace.foldersOf(notes = notes, known = known).map { it.value }
        )
    }

    @Test
    fun `a note placed elsewhere is written there, under the same name`() {
        val step = ActionStep(
            kind = ActionKind.WRITE_FROM_NOTES,
            title = "Summary",
            content = listOf(
                NoteDraft(path = RelativePath(value = "Summary.md"), text = "# Summary")
            )
        )

        val placed = NewNotePlace.placed(step = step, folder = RelativePath(value = "Recipes"))

        assertEquals(
            expected = listOf("", "Recipes", "Recipes/Summary.md"),
            actual = listOf(
                NewNotePlace.of(step = step).value,
                NewNotePlace.of(step = placed).value,
                placed.content.single().path.value
            )
        )
    }

    @Test
    fun `a new note with no folder asked for goes beside the open note, not to the root`() {
        val checked = CheckPlanUseCase()(
            steps = listOf(
                PlannedStep(
                    kind = ActionKind.CREATE_NOTE,
                    fields = mapOf(ActionField.TITLE to "Ideas")
                )
            ),
            notes = notes,
            openNote = RelativePath(value = "Recipes/Arepas.md")
        )

        assertEquals(
            expected = "Recipes",
            actual = (checked as Outcome.Success).value.single().folder?.value
        )
    }

    // The fourth review of 2026-12-20: the index was retitled by replacing "# Journal\n" anywhere, so a
    // "## Journal" heading lost its level; only the first-level title is retitled now.
    @Test
    fun `an index placed elsewhere is retitled at its title only`() {
        val step = ActionStep(
            kind = ActionKind.NOTES_FROM_TEXT,
            content = listOf(
                NoteDraft(
                    path = RelativePath(value = "Journal/Journal.md"),
                    text = "## Journal\nNotes\n# Journal\nEnd"
                )
            )
        )

        assertEquals(
            expected = "## Journal\nNotes\n# Contracts\nEnd",
            actual = NewNotePlace
                .placed(step = step, folder = RelativePath(value = "Contracts"))
                .content
                .single()
                .text
        )
    }
}
