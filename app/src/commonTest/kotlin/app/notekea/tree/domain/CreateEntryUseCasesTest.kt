package app.notekea.tree.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.notes.domain.CreateNoteUseCase
import app.notekea.core.notes.domain.CreateNotes
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.NewNoteDefaults
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class CreateEntryUseCasesTest {
    private val operations = FakeNoteFileOperations()
    private val createNote = CreateNotes.withoutProperties(operations)
    private val createFolder = CreateFolderUseCase(operations)

    @Test
    fun `a note takes the base name, then the next free number`() = runTest {
        val first = createNote(VAULT, IDEAS, UNTITLED)

        operations.existing += IDEAS.child("Untitled 1.md")

        val second = createNote(VAULT, IDEAS, UNTITLED)

        assertEquals(
            listOf(
                success("Ideas/Untitled.md"),
                success("Ideas/Untitled 2.md")
            ),
            listOf(first, second)
        )
    }

    // The developer's request of 2026-11-14: a new note starts with the day it was created and its tags.
    @Test
    fun `a new note is written with its default properties`() = runTest {
        val store = FakeNoteContentStore()

        val create = CreateNoteUseCase(
            operations,
            store,
            NewNoteDefaults(
                FakeLocalCalendar(),
                object : Clock {
                    override fun now(): Instant = Instant.parse("2026-11-14T09:00:00Z")
                }
            )
        )

        create(VAULT, IDEAS, UNTITLED)

        assertEquals(
            "---\ncreated: 2026-11-14\n---\n",
            store.texts[IDEAS.child("Untitled.md")]
        )
    }

    @Test
    fun `a folder has no extension and is numbered the same way`() = runTest {
        operations.existing += RelativePath("Untitled folder")

        assertEquals(
            success("Untitled folder 1"),
            createFolder(
                VAULT,
                RelativePath.ROOT,
                "Untitled folder"
            )
        )
    }

    @Test
    fun `a name taken while creating moves on to the next one`() = runTest {
        operations.takenOnCreate += IDEAS.child("Untitled.md")

        assertEquals(
            success("Ideas/Untitled 1.md"),
            createNote(VAULT, IDEAS, UNTITLED)
        )
    }

    @Test
    fun `other failures are returned as they are, and a full folder reports the name as taken`() = runTest {
        operations.failure = NotesError.EntryMissing(IDEAS.value)

        val missingFolder = createNote(VAULT, IDEAS, UNTITLED)

        operations.failure = null

        operations.existing +=
            (0 until 1_000).map { IDEAS.child(if (it == 0) "x.md" else "x $it.md") }

        assertEquals(
            listOf(
                Outcome.Failure(NotesError.EntryMissing(IDEAS.value)),
                Outcome.Failure(NotesError.NameTaken("x.md"))
            ),
            listOf(
                missingFolder,
                createNote(VAULT, IDEAS, "x")
            )
        )
    }

    private fun success(path: String): Outcome<RelativePath, NotesError> = Outcome.Success(
        RelativePath(path)
    )

    companion object {
        private const val UNTITLED = "Untitled"
        private val IDEAS = RelativePath("Ideas")
    }
}
