package app.notekea.editor.presentation.viewmodel

import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.SaveStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The editor over real use cases and fake ports. The open note is polled forever, so time only moves with
 * [advanceTimeBy] and [runCurrent], never `advanceUntilIdle`, and every test ends by cancelling the ViewModel's scope.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest : EditorViewModelTestBase() {
    @Test
    fun `an opened note shows its body, and edits are saved a second after the last keystroke`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)

            val opened = viewModel.buffer.text.toString()

            type("# Arepas reina\n")
            advanceTimeBy(HALF_SECOND_MILLIS)
            val beforeTheDelay = store.texts.getValue(AREPAS)
            advanceTimeBy(SECOND_MILLIS)
            runCurrent()

            assertEquals(
                listOf(
                    "# Arepas\n",
                    AREPAS_TEXT,
                    "---\ntags: [recipe]\n---\n# Arepas reina\n"
                ),
                listOf(opened, beforeTheDelay, store.texts.getValue(AREPAS))
            )

            assertEquals(SaveStatus.SAVED, viewModel.state.value.saveStatus)
        }

    @Test
    fun `typing shows unsaved, and undoing every edit leaves nothing to save`() = runViewModelTest(::viewModel) {
        open(AREPAS)

        type("# Changed\n")
        val unsaved = viewModel.state.value.saveStatus
        type("# Arepas\n")
        advanceTimeBy(TWO_SECONDS_MILLIS)
        runCurrent()

        assertEquals(
            listOf(SaveStatus.UNSAVED, SaveStatus.NONE),
            listOf(unsaved, viewModel.state.value.saveStatus)
        )

        assertEquals(
            AREPAS_TEXT,
            store.texts.getValue(AREPAS)
        )
    }

    @Test
    fun `save, opening another note and closing the window all save at once`() = runViewModelTest(::viewModel) {
        val flushed = CompletableDeferred<Boolean>()
        open(AREPAS)

        type("Saved by the shortcut")
        viewModel.onIntent(EditorIntent.OnSaveShortcut)
        runCurrent()
        val bySave = store.texts.getValue(AREPAS)
        type("Saved before switching")
        open(WELCOME)
        val bySwitch = store.texts.getValue(AREPAS)
        type("Saved before closing")
        viewModel.onIntent(EditorIntent.OnFlushRequest(flushed))
        runCurrent()

        assertEquals(
            listOf(
                "---\ntags: [recipe]\n---\nSaved by the shortcut",
                "---\ntags: [recipe]\n---\nSaved before switching",
                "Saved before closing"
            ),
            listOf(bySave, bySwitch, store.texts.getValue(WELCOME))
        )

        assertEquals(true, flushed.isCompleted)
    }

    @Test
    fun `a last save that fails unexpectedly still lets the window close`() = runViewModelTest(::viewModel) {
        val flushed = CompletableDeferred<Boolean>()
        open(AREPAS)
        type("Typed")
        store.onRead = { error("a bug") }

        viewModel.onIntent(EditorIntent.OnFlushRequest(flushed))
        runCurrent()

        assertEquals(true, flushed.isCompleted)
    }

    @Test
    fun `the editor's own save is not taken for an outside change`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        type("Mine")
        viewModel.onIntent(EditorIntent.OnSaveShortcut)
        runCurrent()

        scanner.addNote(
            file(AREPAS.value, 1L)
        )

        advanceTimeBy(TWO_SECONDS_MILLIS)

        assertEquals(
            false to "Mine",
            viewModel.state.value.hasConflict to viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `the folder above the title asks the window to show it in Files`() = runViewModelTest(::viewModel) {
        val effects = collectEffects()
        open(AREPAS)

        viewModel.onIntent(EditorIntent.OnFolderReveal)
        runCurrent()

        assertEquals(
            listOf<EditorEffect>(
                EditorEffect.RevealFolder(RelativePath("Recipes"))
            ),
            effects.filterIsInstance<EditorEffect.RevealFolder>()
        )
    }

    @Test
    fun `leaving the text saves at once`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        type("Saved on focus loss")

        viewModel.onIntent(EditorIntent.OnFocusLost)
        runCurrent()

        assertEquals(
            "---\ntags: [recipe]\n---\nSaved on focus loss",
            store.texts.getValue(AREPAS)
        )
    }

    @Test
    fun `a note that cannot be read shows the error until a retry opens it`() = runViewModelTest(::viewModel) {
        val missing = RelativePath("Missing.md")
        open(missing)
        val failed = viewModel.state.value.loadError

        store.texts[missing] = "Found"
        viewModel.onIntent(EditorIntent.OnRetryOpen)
        runCurrent()

        assertEquals(
            Triple(NotesError.EntryMissing(missing.value), null, "Found"),
            Triple(
                failed,
                viewModel.state.value.loadError,
                viewModel.buffer.text.toString()
            )
        )
    }

    // The code review of 2026-11-22: a note that failed to open kept the text of the note before it, still editable.
    @Test
    fun `a note that cannot be read leaves no text of the note before it, and nothing to edit`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            store.unreadable += WELCOME

            open(WELCOME)

            assertEquals(
                Triple(NotesError.Unreadable(WELCOME.value), "", false),
                Triple(
                    viewModel.state.value.loadError,
                    viewModel.buffer.text.toString(),
                    viewModel.state.value.isEditable
                )
            )
        }

    @Test
    fun `a refused save is shown and the next save succeeds`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        store.refused += AREPAS

        type("Locked")
        viewModel.onIntent(EditorIntent.OnSaveShortcut)
        runCurrent()
        val error = viewModel.state.value.saveError
        store.refused -= AREPAS
        viewModel.onIntent(EditorIntent.OnSaveShortcut)
        runCurrent()

        assertEquals(
            Triple(
                NotesError.OperationFailed(AREPAS.value),
                null,
                SaveStatus.SAVED
            ),
            Triple(
                error,
                viewModel.state.value.saveError,
                viewModel.state.value.saveStatus
            )
        )
    }

    @Test
    fun `a focus request for the open note gives its text the keyboard at once`() = runViewModelTest(::viewModel) {
        val effects = collectEffects()
        open(AREPAS)
        viewModel.onIntent(EditorIntent.OnFocusRequest())
        runCurrent()
        assertEquals(listOf<EditorEffect>(EditorEffect.FocusText), effects)
    }

    @Test
    fun `a focus request for a note chosen in the quick switcher waits until it has opened`() =
        runViewModelTest(::viewModel) {
            val effects = collectEffects()
            open(AREPAS)

            viewModel.onIntent(EditorIntent.OnFocusRequest(WELCOME))
            runCurrent()
            val beforeOpening = effects.toList()
            open(WELCOME)

            assertEquals(
                emptyList<EditorEffect>() to listOf<EditorEffect>(
                    EditorEffect.FocusText
                ),
                beforeOpening to effects
            )
        }

    @Test
    fun `a focus request is dropped when another note opens instead`() = runViewModelTest(::viewModel) {
        val effects = collectEffects()
        open(AREPAS)
        viewModel.onIntent(EditorIntent.OnFocusRequest(WELCOME))
        runCurrent()
        open(RelativePath("Other.md"))
        open(WELCOME)
        assertEquals(emptyList<EditorEffect>(), effects)
    }
}
