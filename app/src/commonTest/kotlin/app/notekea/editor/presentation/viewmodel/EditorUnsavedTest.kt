package app.notekea.editor.presentation.viewmodel

import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

/** Text that could not be saved is never dropped when the note is left or the window closes. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorUnsavedTest : EditorViewModelTestBase() {
    @Test
    fun `leaving a note with a conflict keeps its text in a copy beside it, and says so`() =
        runViewModelTest(::viewModel) {
            val effects = collectEffects()
            open(AREPAS)
            type("Typed here")
            changeOutside("---\ntags: [recipe]\n---\nFrom another app\n")

            open(WELCOME)

            assertEquals(
                "---\ntags: [recipe]\n---\nTyped here" to
                    EditorEffect.UnsavedKept(AREPAS, COPY),
                store.texts[COPY] to effects.filterIsInstance<EditorEffect.UnsavedKept>().single()
            )
        }

    @Test
    fun `closing the window with a failed save keeps the text, once however many times it is asked`() =
        runViewModelTest(::viewModel) {
            val effects = collectEffects()
            open(AREPAS)
            store.refused += AREPAS
            type("Typed here")

            repeat(2) {
                viewModel.onIntent(EditorIntent.OnFlushRequest())
                runCurrent()
            }

            assertEquals(
                "---\ntags: [recipe]\n---\nTyped here" to 1,
                store.texts[COPY] to effects.filterIsInstance<EditorEffect.UnsavedKept>().size
            )
        }

    @Test
    fun `when even the copy cannot be written, the text comes back with the note`() = runViewModelTest(::viewModel) {
        val effects = collectEffects()
        open(AREPAS)
        store.refused += AREPAS
        operations.failure = NotesError.OperationFailed(AREPAS.value)
        type("Typed here")

        open(WELCOME)
        open(AREPAS)

        assertEquals(
            "Typed here" to EditorEffect.UnsavedKept(AREPAS, null),
            viewModel
                .buffer
                .text
                .toString() to effects.filterIsInstance<EditorEffect.UnsavedKept>().single()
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
    fun `text kept in memory asks before replacing a file changed outside meanwhile`() = runViewModelTest(::viewModel) {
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
        val effects = collectEffects()
        open(AREPAS)
        type("Typed here")

        open(WELCOME)

        assertEquals(
            "---\ntags: [recipe]\n---\nTyped here" to emptyList(),
            store.texts[AREPAS] to effects.filterIsInstance<EditorEffect.UnsavedKept>()
        )
    }

    private companion object {
        val COPY = RelativePath("Recipes/Arepas (unsaved).md")
    }
}
