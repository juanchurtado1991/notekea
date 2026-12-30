package app.notekea.feature.graph.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.ui.mvi.effectsOf
import app.notekea.feature.graph.presentation.model.GraphEffect
import app.notekea.feature.graph.presentation.model.GraphIntent
import app.notekea.feature.graph.presentation.viewmodel.GraphViewModelFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi

@OptIn(ExperimentalCoroutinesApi::class)
class GraphCenterTest : GraphViewModelFixture() {
    @Test
    fun `a renamed center stays the center, whether its new notes come before or after the rename`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))
        send(GraphIntent.OnNotesChange(notesWith(RENAMED)))

        send(GraphIntent.OnRenamed(AREPAS, RENAMED))

        val afterNotes = viewModel.state.value.center

        send(GraphIntent.OnRenamed(RENAMED, AREPAS))

        send(GraphIntent.OnNotesChange(notesWith(AREPAS)))

        assertEquals(listOf(RENAMED, AREPAS), listOf(afterNotes, viewModel.state.value.center))
    }

    @Test
    fun `Esc after a rename opens the note under its new name`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))
        val effects = effectsOf(viewModel)

        send(GraphIntent.OnRenamed(AREPAS, RENAMED))

        send(GraphIntent.OnBack)

        assertEquals(listOf<GraphEffect>(GraphEffect.OpenNote(RENAMED)), effects)
    }

    @Test
    fun `a center chosen before the notes come is kept until they do`() = runGraphTest(
        {
            viewModel.onIntent(GraphIntent.OnShownChange(true))
            viewModel.onIntent(GraphIntent.OnOpen(AREPAS))
            testDispatcher.scheduler.advanceUntilIdle()
        }
    ) {
        val state = viewModel.state.value

        assertEquals(AREPAS to true, state.center to state.dots.any { it.path == MENU })
    }

    private fun notesWith(arepas: RelativePath) = listOf(arepas, MENU, TASKS).map {
        entry(it.value)
    }

    private companion object {
        val RENAMED = RelativePath("Recipes/Arepas reina.md")
    }
}
