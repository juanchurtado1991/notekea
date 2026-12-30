package app.notekea.feature.tree.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.feature.tree.domain.tree.TreeDrop
import app.notekea.feature.tree.domain.tree.TreeRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class MoveAndDuplicateTest {
    private val operations = FakeNoteFileOperations()
    private val contents = FakeNoteContentStore()
    private val move = MoveEntryUseCase(operations)
    private val note = RelativePath("Welcome.md")
    private val recipes = RelativePath("Recipes")

    private fun folderRow(path: String) = TreeRow.Folder(
        RelativePath(path),
        0,
        0,
        false
    )

    private fun noteRow(path: String) = TreeRow.Note(
        RelativePath(path),
        0,
        null
    )

    @Test
    fun `an entry dropped on a folder moves into it under its own name`() = runTest {
        val moved = move(VAULT, note, recipes)

        val target = RelativePath("Recipes/Welcome.md")

        assertEquals(listOf<Any>(Outcome.Success(target), listOf(note to target)), listOf<Any>(moved, operations.moves))
    }

    @Test
    fun `nothing is written over, nothing moves into itself, and a drop where it is changes nothing`() = runTest {
        operations.existing += RelativePath("Recipes/Welcome.md")

        val taken = move(VAULT, note, recipes)
        val intoItself = move(VAULT, recipes, RelativePath("Recipes/Soups"))
        val same = move(VAULT, RelativePath("Recipes/Arepas.md"), recipes)

        assertEquals(
            listOf(
                Outcome.Failure(NotesError.NameTaken("Welcome.md")),
                Outcome.Failure(NotesError.InvalidName),
                Outcome.Success(RelativePath("Recipes/Arepas.md")),
                emptyList<Any>()
            ),
            listOf<Any>(taken, intoItself, same, operations.moves)
        )
    }

    @Test
    fun `a drop goes into the folder under the pointer, beside a note, or to the root`() {
        val dragged = RelativePath("Projects/Plan.md")

        assertEquals(
            listOf("Recipes", "Recipes", "", null, null),
            listOf(
                TreeDrop.folderFor(dragged, folderRow("Recipes")),
                TreeDrop.folderFor(dragged, noteRow("Recipes/Arepas.md")),
                TreeDrop.folderFor(dragged, null),
                TreeDrop.folderFor(dragged, folderRow("Projects")),
                TreeDrop.folderFor(RelativePath("Projects"), folderRow("Projects/Garden"))
            ).map { it?.value }
        )
    }

    @Test
    fun `a copy of a note holds its text, named after it and numbered when taken`() = runTest {
        val arepas = RelativePath("Recipes/Arepas.md")
        contents.texts[arepas] = "# Arepas\n\nTwo cups of flour."
        operations.existing += RelativePath("Recipes/Arepas copy.md")

        val duplicate = DuplicateNoteUseCase(operations, contents)

        val copy = duplicate(VAULT, arepas, "copy")

        val path = RelativePath("Recipes/Arepas copy 1.md")

        assertEquals(
            listOf<Any?>(Outcome.Success(path), "# Arepas\n\nTwo cups of flour."),
            listOf<Any?>(copy, contents.texts[path])
        )
    }

    @Test
    fun `a copy that cannot be written leaves no empty note`() = runTest {
        contents.texts[note] = "# Welcome"
        contents.refused += RelativePath("Welcome copy.md")

        val copy = DuplicateNoteUseCase(operations, contents)(VAULT, note, "copy")

        assertEquals(
            listOf<Any>(Outcome.Failure(NotesError.OperationFailed("Welcome copy.md")), emptySet<RelativePath>()),
            listOf(copy, operations.existing)
        )
    }

    @Test
    fun `a copy of a note that is there but cannot be read says so, not that it is gone`() = runTest {
        contents.unreadable += note

        assertEquals(
            Outcome.Failure(NotesError.Unreadable(note.value)),
            DuplicateNoteUseCase(operations, contents)(VAULT, note, "copy")
        )
    }
}
