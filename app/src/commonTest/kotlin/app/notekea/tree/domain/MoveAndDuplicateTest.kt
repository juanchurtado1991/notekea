package app.notekea.tree.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note dragged into a folder in the tree, and a copy of a note from its menu. */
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

        assertEquals(
            listOf<Any>(Outcome.Success(target), listOf(note to target)),
            listOf<Any>(moved, operations.moves)
        )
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

        val duplicate = DuplicateNoteUseCase(
            operations,
            contents
        )

        val copy = duplicate(VAULT, arepas, "copy")

        val path = RelativePath("Recipes/Arepas copy 1.md")

        assertEquals(
            listOf<Any?>(Outcome.Success(path), "# Arepas\n\nTwo cups of flour."),
            listOf<Any?>(copy, contents.texts[path])
        )
    }

    // The redundancy review of 2026-12-21: a copy the disk refused stayed in the vault as an empty note.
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
}
