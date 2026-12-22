package app.notekea.editor.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorVaultEffect
import app.notekea.editor.presentation.model.PropertyIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Text that could not be saved is never dropped when the note is left or the window closes. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorUnsavedTest : EditorViewModelTestBase() {
    @Test
    fun `leaving a note with a conflict keeps its text in a copy beside it, and says so`() =
        runViewModelTest(::viewModel) {
            val effects = collectVaultEffects()
            open(AREPAS)
            type("Typed here")
            changeOutside("---\ntags: [recipe]\n---\nFrom another app\n")

            open(WELCOME)

            assertEquals(
                "---\ntags: [recipe]\n---\nTyped here" to
                    EditorVaultEffect.UnsavedKept(AREPAS, COPY),
                store.texts[COPY] to effects.filterIsInstance<EditorVaultEffect.UnsavedKept>().single()
            )
        }

    @Test
    fun `closing the window with a failed save keeps the text, once however many times it is asked`() =
        runViewModelTest(::viewModel) {
            val effects = collectVaultEffects()
            open(AREPAS)
            store.refused += AREPAS
            type("Typed here")

            repeat(2) {
                viewModel.onIntent(EditorIntent.OnFlushRequest())
                runCurrent()
            }

            assertEquals(
                "---\ntags: [recipe]\n---\nTyped here" to 1,
                store.texts[COPY] to effects.filterIsInstance<EditorVaultEffect.UnsavedKept>().size
            )
        }

    @Test
    fun `when even the copy cannot be written, the text comes back with the note`() = runViewModelTest(::viewModel) {
        val effects = collectVaultEffects()
        open(AREPAS)
        store.refused += AREPAS
        operations.failure = NotesError.OperationFailed(AREPAS.value)
        type("Typed here")

        open(WELCOME)
        open(AREPAS)

        assertEquals(
            "Typed here" to EditorVaultEffect.UnsavedKept(AREPAS, null),
            viewModel
                .buffer
                .text
                .toString() to effects.filterIsInstance<EditorVaultEffect.UnsavedKept>().single()
        )
    }

    @Test
    fun `text no copy could hold comes back each time, however many times the note is left`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            store.refused += AREPAS
            operations.failure = NotesError.OperationFailed(AREPAS.value)
            type("Typed here")

            repeat(2) {
                open(WELCOME)
                open(AREPAS)
            }

            assertEquals(
                "Typed here",
                viewModel.buffer.text.toString()
            )
        }

    @Test
    fun `text no copy could hold comes back whole after Notekea is opened again, until it is saved`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            refuseNoteAndCopy()
            viewModel.onIntent(PropertyIntent.OnSourceEdit(AREPAS, "tags: [dinner]"))
            type("Typed here")
            open(WELCOME)
            store.refused.clear()

            // Another run of the app: nothing of the first is left but the disk.
            val reopened = fixture.create()

            listOf(EditorIntent.OnOpen(AREPAS), EditorIntent.OnSaveShortcut, EditorIntent.OnOpen(null)).forEach {
                reopened.onIntent(it)
                runCurrent()
            }

            reopened.viewModelScope.cancel()

            assertEquals("---\ntags: [dinner]\n---\nTyped here", store.texts[AREPAS])
            assertTrue(fixture.drafts.drafts.isEmpty())
        }

    // Only leaving the note deleted the draft: after a crash it came back over what was written since.
    @Test
    fun `a draft saved again does not come back over newer text, the note never left`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            refuseNoteAndCopy()
            type("Typed here")
            open(WELCOME)
            store.refused.clear()
            open(AREPAS)

            listOf("Typed here, saved", "Newer text").forEach {
                type(it)
                viewModel.onIntent(EditorIntent.OnSaveShortcut)
                runCurrent()
            }

            val reopened = fixture.create()
            reopened.onIntent(EditorIntent.OnOpen(AREPAS))
            runCurrent()
            val shown = reopened.buffer.text.toString() to reopened.state.value.hasConflict
            reopened.viewModelScope.cancel()

            assertEquals("Newer text" to false, shown)
        }

    @Test
    fun `a link update told late leaves the question a draft asks`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        refuseNoteAndCopy()
        type("Typed here")
        open(WELCOME)
        store.refused.clear()
        store.texts[AREPAS] = "See [[Reina]].\n"
        open(AREPAS)

        viewModel.onIntent(EditorIntent.OnNoteRewritten(AREPAS))
        advanceTimeBy(TWO_SECONDS_MILLIS)
        runCurrent()

        assertEquals(
            Triple(true, "Typed here", "See [[Reina]].\n"),
            Triple(viewModel.state.value.hasConflict, viewModel.buffer.text.toString(), store.texts[AREPAS])
        )
    }

    @Test
    fun `closing hears that text is not safe when keeping it fails unexpectedly`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        refuseNoteAndCopy()
        fixture.drafts.onWrite = { error("bug") }
        type("Typed here")

        assertEquals(false, flush())
    }

    @Test
    fun `closing hears that text is only in memory while no disk takes it, and that it is safe once one does`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            refuseNoteAndCopy()
            fixture.drafts.isFull = true
            type("Typed here")

            val whileFull = flush()
            fixture.drafts.isFull = false

            assertEquals(
                listOf(false, true),
                listOf(whileFull, flush())
            )
        }

    @Test
    fun `text kept apart asks before replacing a file changed outside meanwhile`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        store.refused += AREPAS
        operations.failure = NotesError.OperationFailed(AREPAS.value)
        type("Typed here")
        open(WELCOME)
        store.refused -= AREPAS
        store.texts[AREPAS] = "From another app\n"

        open(AREPAS)
        advanceTimeBy(TWO_SECONDS_MILLIS)
        runCurrent()

        assertEquals(
            Triple(true, "Typed here", "From another app\n"),
            Triple(
                viewModel.state.value.hasConflict,
                viewModel.buffer.text.toString(),
                store.texts[AREPAS]
            )
        )
    }

    @Test
    fun `a copy that cannot be written leaves no empty note beside the draft`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        store.refused += setOf(AREPAS, COPY)
        type("Typed here")

        open(WELCOME)

        assertEquals(
            false,
            COPY in operations.existing
        )
    }

    @Test
    fun `a note that fails unexpectedly while it opens says so, and never shows as the previous note's text`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)

            store.onRead = { error("bug") }

            open(WELCOME)

            assertEquals(
                NotesError.OperationFailed(WELCOME.value),
                viewModel.state.value.loadError
            )
        }

    @Test
    fun `leaving a saved note keeps nothing`() = runViewModelTest(::viewModel) {
        val effects = collectVaultEffects()
        open(AREPAS)
        type("Typed here")

        open(WELCOME)

        assertEquals(
            "---\ntags: [recipe]\n---\nTyped here" to emptyList(),
            store.texts[AREPAS] to effects.filterIsInstance<EditorVaultEffect.UnsavedKept>()
        )
    }

    private fun refuseNoteAndCopy() {
        store.refused += AREPAS
        operations.failure = NotesError.OperationFailed(AREPAS.value)
    }

    private suspend fun TestScope.flush(): Boolean {
        val done = CompletableDeferred<Boolean>()
        viewModel.onIntent(EditorIntent.OnFlushRequest(done))
        runCurrent()
        return done.await()
    }

    private companion object {
        val COPY = RelativePath("Recipes/Arepas (unsaved).md")
    }
}
