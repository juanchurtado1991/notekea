package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.shell.data.ChatRunnerFixture.Companion.VAULT
import app.notekea.shell.domain.ChatVaultChange
import app.notekea.tree.domain.Bookmarks
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The chat's steps as the code review of 2026-12-11 found them: Done or Undone said of a property or a folder never
 * written, the bookmarks and the window told nothing of the chat's moves, and a rename to a name taken said the note
 * was not found.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatStepsDoneTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store
    private val notes = listOf(entry(path = HOME.value))

    @Test
    fun `a property the disk refuses fails the step as not written instead of saying done`() =
        runTest {
            store.texts[HOME] = "# Home\n"
            store.refused += HOME

            assertEquals(
                expected = Outcome.Failure(error = ActionProblem.NotWritten(name = "Home")),
                actual = fixture.run(notes, status())
            )
        }

    @Test
    fun `a property on a note changed while it was set fails the step and leaves the change`() =
        runTest {
            val edited = "# Home\nMine\n"
            store.texts[HOME] = edited
            // The step's first two reads began before the person's edit; the check before writing sees it.
            store.staleReads += listOf("# Home\n", "# Home\n")

            val changed = Outcome.Failure(error = ActionProblem.NoteChanged(name = "Home"))

            assertEquals(
                expected = listOf(changed, edited),
                actual = listOf(fixture.run(notes, status()), store.texts[HOME])
            )
        }

    @Test
    fun `Undo of a text the person changed since says it could not, and leaves their text`() =
        runTest {
            store.texts[HOME] = "# Home\n"
            val done = fixture.run(notes, appended(text = "Call Ana"))
            val edited = store.texts.getValue(HOME) + "Mine\n"
            store.texts[HOME] = edited

            val undone = fixture.undo(done = done)

            assertEquals(
                expected = listOf(Outcome.Failure(error = ActionProblem.CannotUndo), edited),
                actual = listOf(undone, store.texts[HOME])
            )
        }

    @Test
    fun `bookmarks follow the chat's moves and trashes, and the window is told of each`() =
        runTest {
            val seen = mutableListOf<String>()

            backgroundScope.launch(context = UnconfinedTestDispatcher(scheduler = testScheduler)) {
                fixture.changes.changes.collect { seen += described(change = it) }
            }

            fixture.bookmarks.saved[VAULT] = Bookmarks(paths = listOf(HOME))

            val move = ActionStep(kind = ActionKind.MOVE, notes = listOf(HOME), target = ARCHIVE)
            fixture.run(notes, move)
            fixture.run(notes, ActionStep(kind = ActionKind.BOOKMARK, notes = listOf(PLAN)))
            fixture.run(notes, ActionStep(kind = ActionKind.TRASH, notes = listOf(ARCHIVED)))

            assertEquals(
                expected = listOf(PLAN) to listOf(
                    "bookmarks",
                    "moved Home.md Archive/Home.md",
                    "bookmarks",
                    "bookmarks",
                    "trashed Archive/Home.md"
                ),
                actual = fixture.bookmarks.saved.getValue(VAULT).paths to seen
            )
        }

    @Test
    fun `a folder not made fails, its parents are made first, and a name taken says so`() =
        runTest {
            fixture.run(notes, folder(path = "Projects/2026"))
            val nested = fixture.operations.existing.toSet()

            fixture.operations.failure = NotesError.NameTaken(name = "Ideas.md")

            val renamed = fixture.run(
                notes,
                ActionStep(kind = ActionKind.RENAME, notes = listOf(DRAFT), title = "Ideas")
            )

            val made = fixture.run(notes, folder(path = "Archive"))

            assertEquals(
                expected = listOf<Any?>(
                    setOf(RelativePath(value = "Projects"), RelativePath(value = "Projects/2026")),
                    Outcome.Failure(error = ActionProblem.Exists(path = IDEAS)),
                    Outcome.Failure(error = ActionProblem.UnknownFolder(name = "Archive"))
                ),
                actual = listOf(nested, renamed, made)
            )
        }

    private fun status() = ActionStep(
        kind = ActionKind.SET_PROPERTY,
        notes = listOf(HOME),
        property = "status",
        value = "done"
    )

    private fun appended(text: String) = ActionStep(
        kind = ActionKind.APPEND_TEXT,
        notes = listOf(HOME),
        text = text
    )

    private fun folder(path: String) = ActionStep(
        kind = ActionKind.CREATE_FOLDER,
        folder = RelativePath(value = path)
    )

    private fun described(change: ChatVaultChange): String = when (change) {
        is ChatVaultChange.Moved -> "moved ${change.from.value} ${change.to.value}"
        is ChatVaultChange.Trashed -> "trashed ${change.path.value}"
        is ChatVaultChange.BookmarksChanged -> "bookmarks"
    }

    private companion object {
        val HOME = RelativePath(value = "Home.md")
        val PLAN = RelativePath(value = "Plan.md")
        val DRAFT = RelativePath(value = "Draft.md")
        val IDEAS = RelativePath(value = "Ideas.md")
        val ARCHIVE = RelativePath(value = "Archive")
        val ARCHIVED = RelativePath(value = "Archive/Home.md")
    }
}
