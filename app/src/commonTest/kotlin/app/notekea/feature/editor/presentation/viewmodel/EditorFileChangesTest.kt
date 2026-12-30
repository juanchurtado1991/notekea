package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteFixtures.file
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.feature.editor.presentation.model.EditorEffect
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.EditorVaultEffect
import app.notekea.feature.editor.presentation.model.PropertyIntent
import app.notekea.feature.editor.presentation.model.SaveStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

@OptIn(ExperimentalCoroutinesApi::class)
class EditorFileChangesTest : EditorViewModelTestBase() {
    @Test
    fun `load theirs on a file that cannot be read keeps the question and the text, and says why`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            type("mine\n")
            changeOutside("theirs\n")
            store.unreadable += AREPAS

            viewModel.onIntent(EditorIntent.OnLoadTheirs)
            runCurrent()

            assertEquals(
                listOf(true, false, NotesError.Unreadable(AREPAS.value)),
                viewModel.state.value.run { listOf(hasConflict, isDeleted, saveError) }
            )

            assertEquals("mine\n", viewModel.buffer.text.toString())
        }

    @Test
    fun `a file that could not be read for a moment and is as it was leaves no error behind`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            store.unreadable += AREPAS
            changeOutside(AREPAS_TEXT)
            val during = viewModel.state.value.saveError

            store.unreadable -= AREPAS
            scanner.addNote(file(AREPAS.value, 2L))
            advanceTimeBy(TWO_SECONDS_MILLIS)
            runCurrent()

            assertEquals(
                NotesError.Unreadable(AREPAS.value) to null,
                during to viewModel.state.value.saveError
            )
        }

    @Test
    fun `a save that failed is still told after the file is read as it was`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        store.refused += AREPAS
        type("mine\n")
        autosave()
        changeOutside(AREPAS_TEXT)

        assertEquals(NotesError.OperationFailed(AREPAS.value), viewModel.state.value.saveError)
    }

    @Test
    fun `keep mine never replaces a file that cannot be read`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        type("mine\n")
        changeOutside("theirs\n")
        store.unreadable += AREPAS

        viewModel.onIntent(EditorIntent.OnKeepMine)
        runCurrent()

        assertEquals(
            "theirs\n" to NotesError.Unreadable(AREPAS.value),
            store.texts[AREPAS] to viewModel.state.value.saveError
        )
    }

    @Test
    fun `restore never replaces a file that cannot be read`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        deleteOutside()
        store.texts[AREPAS] = "not text"
        store.unreadable += AREPAS

        viewModel.onIntent(EditorIntent.OnRestore)
        runCurrent()

        assertEquals(
            "not text" to NotesError.Unreadable(AREPAS.value),
            store.texts[AREPAS] to viewModel.state.value.saveError
        )
    }

    @Test
    fun `restore over a file that came back with other text asks instead of replacing it`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            deleteOutside()
            store.texts[AREPAS] = "came back\n"

            viewModel.onIntent(EditorIntent.OnRestore)
            runCurrent()

            assertEquals(
                Triple("came back\n", true, false),
                viewModel
                    .state
                    .value
                    .run { Triple(store.texts[AREPAS], hasConflict, isDeleted) }
            )
        }

    @Test
    fun `text typed in a note whose properties end its file is saved below them and counted from there`() =
        runViewModelTest(::viewModel) {
            putOnDisk(TASKS, "---\ntitle: x\n---")

            open(TASKS)

            type("hello")
            autosave()

            assertEquals("---\ntitle: x\n---\nhello", store.texts[TASKS])

            assertEquals(3, viewModel.state.value.bodyStartLine)
        }

    @Test
    fun `an outside change reloads a note without unsaved edits`() = runViewModelTest(::viewModel) {
        open(AREPAS)

        changeOutside("---\ntags: [recipe]\n---\n# Arepas from the phone\n")

        assertEquals(
            false to "# Arepas from the phone\n",
            viewModel.state.value.hasConflict to viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `the editor's own save, seen while a later one runs, is no outside change`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        type("First")
        viewModel.onIntent(EditorIntent.OnSaveShortcut)
        runCurrent()

        type("First and second")
        val slowDisk = CompletableDeferred<Unit>()
        store.readGate = slowDisk
        viewModel.onIntent(EditorIntent.OnSaveShortcut)

        scanner.addNote(file(AREPAS.value, 2L))

        advanceTimeBy(TWO_SECONDS_MILLIS)
        slowDisk.complete(Unit)
        store.readGate = null
        Snapshot.sendApplyNotifications()
        runCurrent()

        assertEquals(
            Triple(
                false,
                "First and second",
                "---\ntags: [recipe]\n---\nFirst and second"
            ),
            Triple(
                viewModel.state.value.hasConflict,
                viewModel.buffer.text.toString(),
                store.texts.getValue(AREPAS)
            )
        )
    }

    @Test
    fun `an outside change that cannot be read is said, and shown once it can be`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        store.unreadable += AREPAS
        changeOutside("theirs\n")
        val unread = viewModel.state.value.saveError

        store.unreadable -= AREPAS
        scanner.addNote(file(AREPAS.value, 2L))
        advanceTimeBy(TWO_SECONDS_MILLIS)
        runCurrent()

        assertEquals(
            listOf(NotesError.Unreadable(AREPAS.value), null, "theirs\n"),
            listOf(unread, viewModel.state.value.saveError, viewModel.buffer.text.toString())
        )
    }

    @Test
    fun `an outside change with unsaved edits asks, and autosave waits for the answer`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            type("Mine")

            changeOutside("Theirs")
            advanceTimeBy(TWO_SECONDS_MILLIS)
            runCurrent()

            assertEquals(
                Triple(true, "Theirs", "Mine"),
                Triple(
                    viewModel.state.value.hasConflict,
                    store.texts.getValue(AREPAS),
                    viewModel.buffer.text.toString()
                )
            )
        }

    @Test
    fun `keep mine overwrites the outside change with the editor's whole note`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        type("Mine")
        changeOutside("Theirs")

        viewModel.onIntent(EditorIntent.OnKeepMine)
        runCurrent()

        assertEquals(
            "---\ntags: [recipe]\n---\nMine" to false,
            store.texts.getValue(AREPAS) to viewModel.state.value.hasConflict
        )
    }

    @Test
    fun `load theirs drops the unsaved edits`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        type("Mine")
        changeOutside("Theirs")

        viewModel.onIntent(EditorIntent.OnLoadTheirs)
        runCurrent()

        assertEquals(
            Triple("Theirs", false, SaveStatus.NONE),
            Triple(
                viewModel.buffer.text.toString(),
                viewModel.state.value.hasConflict,
                viewModel.state.value.saveStatus
            )
        )
    }

    @Test
    fun `a note deleted while open can be restored with the editor's text`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        type("Still here")

        deleteOutside()
        val deleted = viewModel.state.value.isDeleted
        viewModel.onIntent(EditorIntent.OnRestore)
        runCurrent()

        assertEquals(
            Triple(true, false, "---\ntags: [recipe]\n---\nStill here"),
            Triple(deleted, viewModel.state.value.isDeleted, store.texts.getValue(AREPAS))
        )
    }

    @Test
    fun `a note restored and deleted again at once says so again`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        deleteOutside()
        // The look due now is over, so the next one comes after the note is gone again.
        runCurrent()
        scanner.addNote(file(AREPAS.value))
        viewModel.onIntent(EditorIntent.OnRestore)
        runCurrent()
        advanceTimeBy(HALF_SECOND_MILLIS)
        val isDeletedOnceRestored = viewModel.state.value.isDeleted

        deleteOutside()

        assertEquals(false to true, isDeletedOnceRestored to viewModel.state.value.isDeleted)
    }

    @Test
    fun `closing a deleted note empties the editor and says so`() = runViewModelTest(::viewModel) {
        val effects = collectEffects()
        open(AREPAS)
        deleteOutside()

        viewModel.onIntent(EditorIntent.OnCloseDeleted)
        runCurrent()

        assertEquals(
            Triple(null, "", listOf<EditorEffect>(EditorEffect.Closed)),
            Triple(
                viewModel.state.value.notePath,
                viewModel.buffer.text.toString(),
                effects
            )
        )
    }

    @Test
    fun `text typed in a note taken for deleted is saved once Notekea says where it moved`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            val moved = RelativePath("Recipes/Arepas reina.md")
            deleteOutside()
            type("Typed")
            autosave()
            putOnDisk(moved, AREPAS_TEXT)

            viewModel.onIntent(EditorIntent.OnNoteMoved(AREPAS, moved))
            autosave()

            assertEquals("---\ntags: [recipe]\n---\nTyped", store.texts[moved])
        }

    @Test
    fun `a file deleted and put back as it was asks nothing, and what was typed meanwhile is saved`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            deleteOutside()
            type("Typed")
            autosave()

            changeOutside(AREPAS_TEXT)
            val isAsking = viewModel.state.value.hasConflict
            autosave()

            assertEquals(
                Triple(false, false, "---\ntags: [recipe]\n---\nTyped"),
                Triple(isAsking, viewModel.state.value.isDeleted, store.texts[AREPAS])
            )
        }

    @Test
    fun `after a move in Notekea, edits are saved at the new path only`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        val moved = RelativePath("Recipes/Arepas reina.md")

        store.texts[moved] = store.texts.remove(AREPAS).orEmpty()

        scanner.files.remove(AREPAS)
        scanner.addNote(file(moved.value))

        viewModel.onIntent(EditorIntent.OnNoteMoved(AREPAS, moved))
        type("Edited after the move")
        viewModel.onIntent(EditorIntent.OnSaveShortcut)
        runCurrent()

        assertEquals(
            "---\ntags: [recipe]\n---\nEdited after the move" to null,
            store.texts[moved] to store.texts[AREPAS]
        )
    }

    @Test
    fun `the title renames the note after saving it, and says so for the links to it to follow`() =
        runViewModelTest(::viewModel) {
            val effects = collectVaultEffects()
            open(AREPAS)
            type("Saved before the rename")
            commitTitle("Arepas reina")

            val renamed = RelativePath("Recipes/Arepas reina.md")

            assertEquals("---\ntags: [recipe]\n---\nSaved before the rename", store.texts.getValue(AREPAS))

            assertEquals<Triple<Any?, Any?, Any?>>(
                Triple(
                    renamed,
                    listOf(AREPAS to renamed),
                    listOf<EditorVaultEffect>(EditorVaultEffect.Renamed(AREPAS, renamed))
                ),
                Triple(viewModel.state.value.notePath, operations.moves, effects)
            )
        }

    @Test
    fun `a title and a property of the note left before are never written into the next one`() =
        runViewModelTest(::viewModel) {
            putOnDisk(TASKS, TAGGED_TASKS)
            open(AREPAS)
            val visit = viewModel.state.value.visit
            val edit = PropertyIntent.OnValueChange("tags", PropertyValue.Items(listOf("late")))
            open(TASKS)

            viewModel.onIntent(EditorIntent.OnTitleCommit("Late", visit))
            viewModel.onIntent(PropertyIntent.OnFormEdit(visit, edit))
            runCurrent()

            assertEquals<Pair<List<Pair<RelativePath, RelativePath>>, String?>>(
                emptyList<Pair<RelativePath, RelativePath>>() to TAGGED_TASKS,
                operations.moves to store.texts[TASKS]
            )
        }

    @Test
    fun `a new note with the name of the one deleted shows its own text when it opens`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            store.texts[AREPAS] = "New note\n"

            open(AREPAS)

            assertEquals("New note\n", viewModel.buffer.text.toString())
        }

    @Test
    fun `a note that failed to load is opened again when it is asked for again`() = runViewModelTest(::viewModel) {
        store.unreadable += AREPAS
        open(AREPAS)
        val failed = viewModel.state.value.loadError
        store.unreadable -= AREPAS

        open(AREPAS)

        val state = viewModel.state.value

        assertEquals(
            listOf<Any?>(NotesError.Unreadable(AREPAS.value), "# Arepas\n", null, false, false, null),
            listOf(
                failed,
                viewModel.buffer.text.toString(),
                state.loadError,
                state.hasConflict,
                state.isDeleted,
                state.saveError
            )
        )
    }

    @Test
    fun `a refused title is explained until it is edited, and the same title changes nothing`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)

            commitTitle(" Arepas ")
            commitTitle("a/b")
            val refused = viewModel.state.value.titleError
            viewModel.onIntent(EditorIntent.OnTitleErrorDismiss)

            assertEquals<Triple<Any?, Any?, Any?>>(
                Triple(
                    NotesError.InvalidName,
                    null,
                    emptyList<Pair<RelativePath, RelativePath>>()
                ),
                Triple(refused, viewModel.state.value.titleError, operations.moves)
            )
        }

    @Test
    fun `a save never brings back a note that is gone, it offers to restore it`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        type("Edited")
        store.texts.remove(AREPAS)

        viewModel.onIntent(EditorIntent.OnSaveShortcut)
        runCurrent()

        assertEquals(null to true, store.texts[AREPAS] to viewModel.state.value.isDeleted)
    }

    private companion object {
        const val TAGGED_TASKS = "---\ntags: [work]\n---\nTasks\n"
    }
}
