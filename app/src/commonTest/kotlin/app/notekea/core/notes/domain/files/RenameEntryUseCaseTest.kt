package app.notekea.core.notes.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class RenameEntryUseCaseTest {
    private val operations = FakeNoteFileOperations()
    private val renameEntry = RenameEntryUseCase(operations, ValidateFileNameUseCase())

    @Test
    fun `a note is renamed without typing its extension, and a typed one is not doubled`() = runTest {
        val outcomes = listOf("  Arepas reina ", "Arepas reina.MD").map {
            renameEntry(VAULT, AREPAS, it)
        }

        assertEquals(
            List(2) {
                Outcome.Success(RelativePath("Recipes/Arepas reina.md"))
            },
            outcomes
        )
    }

    @Test
    fun `a folder keeps the name as typed`() = runTest {
        assertEquals(
            Outcome.Success(RelativePath("Cooking.notes")),
            renameEntry(
                VAULT,
                RelativePath("Recipes"),
                "Cooking.notes"
            )
        )
    }

    @Test
    fun `a note's name is measured with its extension`() = runTest {
        val fits = "a".repeat(252)

        assertEquals(
            listOf<Outcome<RelativePath, NotesError>>(
                Outcome.Success(RelativePath("Recipes/$fits.md")),
                Outcome.Failure(NotesError.InvalidName)
            ),
            listOf(fits, fits + "a").map {
                renameEntry(VAULT, AREPAS, it)
            }
        )
    }

    @Test
    fun `invalid and hidden names are refused without touching the disk`() = runTest {
        val outcomes = listOf("", "  .md", "a/b", "Arepas: reina", ".secret").map {
            renameEntry(VAULT, AREPAS, it)
        }

        assertEquals(
            List(size = 4) { Outcome.Failure(NotesError.InvalidName) } +
                Outcome.Failure(NotesError.HiddenName),
            outcomes
        )

        assertEquals(emptyList(), operations.moves)
    }

    @Test
    fun `keeping the same name changes nothing and a move failure is returned`() = runTest {
        val unchanged = renameEntry(VAULT, AREPAS, "Arepas")

        operations.failure = NotesError.NameTaken("Pasta e fagioli.md")

        val taken = renameEntry(VAULT, AREPAS, "Pasta e fagioli")

        assertEquals(
            listOf(Outcome.Success(AREPAS), Outcome.Failure(NotesError.NameTaken("Pasta e fagioli.md"))),
            listOf(unchanged, taken)
        )

        assertEquals(emptyList(), operations.moves)
    }

    companion object {
        private val AREPAS = RelativePath("Recipes/Arepas.md")
    }
}
