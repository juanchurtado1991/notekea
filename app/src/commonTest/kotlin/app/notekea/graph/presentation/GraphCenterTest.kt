package app.notekea.graph.presentation

import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.effectsOf
import app.notekea.graph.presentation.model.GraphEffect
import app.notekea.graph.presentation.model.GraphIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals

/** The note the graph goes around, kept through a rename and through notes that have not come yet. */
@OptIn(ExperimentalCoroutinesApi::class)
class GraphCenterTest : GraphViewModelFixture() {
    @Test
    fun `a renamed center stays the center, whether its new notes come before or after the rename`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))
        send(GraphIntent.OnNotesChange(notesWith(RENAMED)))

        send(
            GraphIntent.OnRenamed(AREPAS, RENAMED)
        )

        val afterNotes = viewModel.state.value.center

        send(
            GraphIntent.OnRenamed(RENAMED, AREPAS)
        )

        send(GraphIntent.OnNotesChange(notesWith(AREPAS)))

        assertEquals(
            listOf(RENAMED, AREPAS),
            listOf(afterNotes, viewModel.state.value.center)
        )
    }

    @Test
    fun `Esc after a rename opens the note under its new name`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))
        val effects = effectsOf(viewModel)

        send(
            GraphIntent.OnRenamed(AREPAS, RENAMED)
        )

        send(GraphIntent.OnBack)

        assertEquals(
            listOf<GraphEffect>(GraphEffect.OpenNote(RENAMED)),
            effects
        )
    }

    @Test
    fun `a center chosen before the notes come is kept until they do`() = runGraphTest(
        {
            viewModel.onIntent(GraphIntent.OnShownChange(true))
            viewModel.onIntent(GraphIntent.OnOpen(AREPAS))
            dispatcher.scheduler.advanceUntilIdle()
        }
    ) {
        val state = viewModel.state.value

        assertEquals(
            AREPAS to true,
            state.center to state.dots.any { it.path == MENU }
        )
    }

    private fun notesWith(arepas: RelativePath) = listOf(arepas, MENU, TASKS).map {
        entry(it.value)
    }

    private companion object {
        val RENAMED = RelativePath("Recipes/Arepas reina.md")
    }
}
