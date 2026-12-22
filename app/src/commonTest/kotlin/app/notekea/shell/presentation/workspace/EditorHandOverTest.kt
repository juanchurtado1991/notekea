package app.notekea.shell.presentation.workspace

import androidx.lifecycle.viewModelScope
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.viewmodel.EditorViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note whose tab moves to the other pane: two editors over one disk, the source still saving. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorHandOverTest : EditorViewModelTestBase() {
    @Test
    fun `the other pane opens the note with the last keystrokes, and saves it without a false conflict`() =
        runViewModelTest(::viewModel) {
            val destination = fixture.create()

            try {
                open(AREPAS)
                type("Typed just before the move\n")

                backgroundScope.launch {
                    saveInOtherEditors(
                        AREPAS,
                        destination,
                        listOf(viewModel, destination)
                    )

                    destination.onIntent(EditorIntent.OnOpen(AREPAS))
                }

                runCurrent()
                viewModel.onIntent(EditorIntent.OnOpen(WELCOME))
                runCurrent()

                assertEquals(
                    "Typed just before the move\n",
                    destination.buffer.text.toString()
                )

                advanceTimeBy(TWO_SECONDS_MILLIS)
                runCurrent()

                assertEquals(false, destination.state.value.hasConflict)
            } finally {
                destination.viewModelScope.cancel()
            }
        }

    @Test
    fun `an editor that saved first and moved on is not waited for, and one on another note stays out of it`() =
        runViewModelTest(::viewModel) {
            val destination = fixture.create()

            try {
                open(WELCOME)

                backgroundScope.launch {
                    saveInOtherEditors(
                        AREPAS,
                        destination,
                        listOf(viewModel, destination)
                    )

                    destination.onIntent(EditorIntent.OnOpen(AREPAS))
                }

                runCurrent()

                assertEquals(AREPAS, destination.state.value.notePath)
            } finally {
                destination.viewModelScope.cancel()
            }
        }
}
