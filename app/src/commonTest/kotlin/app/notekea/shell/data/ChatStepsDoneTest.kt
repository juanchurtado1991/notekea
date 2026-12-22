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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Done or Undone only for what was written, bookmarks and window follow the chat's moves, and a taken name says so. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatStepsDoneTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store
    private val notes = listOf(entry(HOME.value))

    @Test
    fun `a property the disk refuses fails the step as not written instead of saying done`() = runTest {
        store.texts[HOME] = "# Home\n"
        store.refused += HOME

        assertEquals(
            Outcome.Failure(ActionProblem.NotWritten("Home")),
            fixture.run(notes, status())
        )
    }

    @Test
    fun `a property on a note changed while it was set fails the step and leaves the change`() = runTest {
        val edited = "# Home\nMine\n"
        store.texts[HOME] = edited
        // The step's first two reads began before the person's edit; the check before writing sees it.
        store.staleReads += listOf("# Home\n", "# Home\n")

        val changed = Outcome.Failure(ActionProblem.NoteChanged("Home"))

        assertEquals(
            listOf(changed, edited),
            listOf(fixture.run(notes, status()), store.texts[HOME])
        )
    }

    @Test
    fun `Undo of a text the person changed since says it could not, and leaves their text`() = runTest {
        store.texts[HOME] = "# Home\n"
        val done = fixture.run(notes, appended("Call Ana"))
        val edited = store.texts.getValue(HOME) + "Mine\n"
        store.texts[HOME] = edited

        val undone = fixture.undo(done)

        assertEquals(
            listOf(Outcome.Failure(ActionProblem.CannotUndo), edited),
            listOf(undone, store.texts[HOME])
        )
    }

    @Test
    fun `a tag the disk refuses fails the step instead of saying done`() = runTest {
        store.texts[HOME] = "# Home\n"
        store.refused += HOME

        assertEquals(
            Outcome.Failure(ActionProblem.NotWritten("Home")),
            fixture.run(notes, ActionStep(ActionKind.ADD_TAG, listOf(HOME), tag = "food"))
        )
    }

    @Test
    fun `Undo removes the folders made, and says it could not while one holds a note`() = runTest {
        val files = fixture.operations.existing
        val empty = fixture.undo(fixture.run(notes, folder("Projects/2026")))
        val afterEmpty = files.toSet()

        val made = fixture.run(notes, folder("Archive"))
        files += ARCHIVED
        val used = fixture.undo(made)

        assertEquals(
            listOf(Outcome.Success(Unit), emptySet<RelativePath>()) to
                listOf(Outcome.Failure(ActionProblem.CannotUndo), setOf(ARCHIVE, ARCHIVED)),
            listOf(empty, afterEmpty) to listOf(used, files.toSet())
        )
    }

    @Test
    fun `Undo brings back the theme the plan changed`() = runTest {
        val before = fixture.appearance.observe().first()
        val done = fixture.run(notes, ActionStep(ActionKind.SET_THEME, theme = "dark forest"))
        val changed = fixture.appearance.observe().first()

        val undone = fixture.undo(done)

        assertEquals(
            listOf(true, Outcome.Success(Unit), before),
            listOf(changed != before, undone, fixture.appearance.observe().first())
        )
    }

    @Test
    fun `a plan that fails leaves no folder it made`() = runTest {
        fixture.run(
            notes,
            folder("Archive/2026"),
            ActionStep(ActionKind.APPEND_TEXT, listOf(DRAFT), text = "x")
        )

        assertEquals(emptySet(), fixture.operations.existing.toSet())
    }

    @Test
    fun `what went to the trash is never said undone, and alone offers no Undo`() = runTest {
        fixture.operations.existing += listOf(HOME, PLAN)
        store.texts[DRAFT] = "# Draft\n"
        val alone = fixture.run(notes, ActionStep(ActionKind.TRASH, listOf(PLAN)))

        val mixed = fixture.run(
            notes,
            ActionStep(ActionKind.APPEND_TEXT, listOf(DRAFT), text = "x"),
            ActionStep(ActionKind.TRASH, listOf(HOME))
        )

        assertEquals(
            listOf(false, true, Outcome.Failure(ActionProblem.CannotUndo), "# Draft\n"),
            listOf(
                alone.valueOrNull()?.canUndo,
                mixed.valueOrNull()?.canUndo,
                fixture.undo(mixed),
                store.texts[DRAFT]
            )
        )
    }

    @Test
    fun `bookmarks follow the chat's moves and trashes, and the window is told of each`() = runTest {
        val seen = mutableListOf<String>()

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            fixture.changes.changes.collect { seen += described(it) }
        }

        fixture.bookmarks.saved[VAULT] = Bookmarks(listOf(HOME))

        val move = ActionStep(ActionKind.MOVE, listOf(HOME), target = ARCHIVE)
        fixture.run(notes, move)
        fixture.run(notes, ActionStep(ActionKind.BOOKMARK, listOf(PLAN)))
        fixture.run(notes, ActionStep(ActionKind.TRASH, listOf(ARCHIVED)))

        assertEquals(
            listOf(PLAN) to listOf(
                "bookmarks",
                "moved Home.md Archive/Home.md",
                "bookmarks",
                "bookmarks",
                "trashed Archive/Home.md"
            ),
            fixture.bookmarks.saved
                .getValue(VAULT)
                .paths to seen
        )
    }

    @Test
    fun `the window is told of a note the chat rewrote, and again when Undo takes it back`() = runTest {
        val seen = mutableListOf<String>()

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            fixture.changes.changes.collect { seen += described(it) }
        }

        store.texts[HOME] = "# Home\n"
        val done = fixture.run(notes, appended("Buy corn"))
        val told = seen.toList()
        fixture.undo(done)

        assertEquals(
            listOf("rewritten Home.md") to listOf("rewritten Home.md", "rewritten Home.md"),
            told to seen
        )
    }

    @Test
    fun `a folder not made fails, its parents are made first, and a name taken says so`() = runTest {
        fixture.run(notes, folder("Projects/2026"))
        val nested = fixture.operations.existing.toSet()

        fixture.operations.failure = NotesError.NameTaken("Ideas.md")

        val renamed = fixture.run(
            notes,
            ActionStep(ActionKind.RENAME, listOf(DRAFT), title = "Ideas")
        )

        val made = fixture.run(notes, folder("Archive"))

        assertEquals(
            listOf<Any?>(
                setOf(RelativePath("Projects"), RelativePath("Projects/2026")),
                Outcome.Failure(ActionProblem.Exists(IDEAS)),
                Outcome.Failure(ActionProblem.UnknownFolder("Archive"))
            ),
            listOf(nested, renamed, made)
        )
    }

    private fun status() = ActionStep(
        ActionKind.SET_PROPERTY,
        listOf(HOME),
        property = "status",
        value = "done"
    )

    private fun appended(text: String) = ActionStep(
        ActionKind.APPEND_TEXT,
        listOf(HOME),
        text = text
    )

    private fun folder(path: String) = ActionStep(
        ActionKind.CREATE_FOLDER,
        folder = RelativePath(path)
    )

    private fun described(change: ChatVaultChange): String = when (change) {
        is ChatVaultChange.Moved -> "moved ${change.from.value} ${change.to.value}"
        is ChatVaultChange.Rewritten -> "rewritten ${change.path.value}"
        is ChatVaultChange.Trashed -> "trashed ${change.path.value}"
        is ChatVaultChange.BookmarksChanged -> "bookmarks"
    }

    private companion object {
        val HOME = RelativePath("Home.md")
        val PLAN = RelativePath("Plan.md")
        val DRAFT = RelativePath("Draft.md")
        val IDEAS = RelativePath("Ideas.md")
        val ARCHIVE = RelativePath("Archive")
        val ARCHIVED = RelativePath("Archive/Home.md")
    }
}
