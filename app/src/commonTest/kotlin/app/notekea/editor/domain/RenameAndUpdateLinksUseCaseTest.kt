package app.notekea.editor.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.FakeNoteScanner
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.LinkUpdateResult
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class RenameAndUpdateLinksUseCaseTest {
    private val scanner = FakeNoteScanner()
    private val operations = FakeNoteFileOperations()
    private val store = FakeNoteContentStore()
    private val renameAndUpdateLinks = RenameAndUpdateLinksUseCase(
        scanner,
        RenameEntryUseCase(
            operations,
            ValidateFileNameUseCase()
        ),
        UpdateLinksAfterRenameUseCase(
            PlanLinkUpdatesUseCase(
                store,
                JetBrainsMarkdownLinkFinder()
            ),
            ApplyLinkUpdatesUseCase(store)
        )
    )

    @Test
    fun `the note is renamed and the notes that link to it follow`() = runTest {
        addNote(AREPAS, "# Arepas")

        addNote(WELCOME, "Cook [[Arepas]].")

        val outcome = renameAndUpdateLinks(
            VAULT,
            RelativePath(AREPAS),
            "Arepas reina"
        )

        assertEquals(
            Outcome.Success(
                RenamedEntry(
                    RelativePath("Recipes/Arepas reina.md"),
                    LinkUpdateResult(
                        listOf(RelativePath(WELCOME)),
                        emptyList(),
                        mapOf(RelativePath(value = WELCOME) to "Cook [[Arepas]].")
                    )
                )
            ),
            outcome
        )

        assertEquals(
            "Cook [[Arepas reina]].",
            store.texts.getValue(RelativePath(WELCOME))
        )
    }

    @Test
    fun `the same name changes nothing, and a refused or unlisted rename is reported`() = runTest {
        addNote(AREPAS, "# Arepas")

        addNote(WELCOME, "Cook [[Arepas]].")

        val same = renameAndUpdateLinks(
            VAULT,
            RelativePath(AREPAS),
            "Arepas"
        )

        val hidden = renameAndUpdateLinks(
            VAULT,
            RelativePath(AREPAS),
            ".Arepas"
        )

        scanner.failure = NotesError.VaultMissing(VAULT)

        val missing = renameAndUpdateLinks(
            VAULT,
            RelativePath(AREPAS),
            "Other"
        )

        assertEquals(
            listOf(
                Outcome.Success(
                    RenamedEntry(RelativePath(AREPAS), null)
                ),
                Outcome.Failure(NotesError.HiddenName),
                Outcome.Failure(NotesError.VaultMissing(VAULT))
            ),
            listOf(same, hidden, missing)
        )

        assertEquals(emptyList(), operations.moves)
    }

    private fun addNote(path: String, text: String) {
        scanner.addNote(file(path))
        operations.existing += RelativePath(path)
        store.texts[RelativePath(path)] = text
    }

    companion object {
        private const val AREPAS = "Recipes/Arepas.md"
        private const val WELCOME = "Welcome.md"
    }
}
