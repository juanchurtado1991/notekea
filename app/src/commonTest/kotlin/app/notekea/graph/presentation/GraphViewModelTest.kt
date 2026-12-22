package app.notekea.graph.presentation

import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.effectsOf
import app.notekea.graph.presentation.model.GraphDirection
import app.notekea.graph.presentation.model.GraphEffect
import app.notekea.graph.presentation.model.GraphIntent
import app.notekea.graph.presentation.model.GraphScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals

class GraphViewModelTest : GraphViewModelFixture() {

    @Test
    fun `from a note it opens small, around that note, with its preview`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))

        val state = viewModel.state.value

        assertEquals(
            Triple(
                GraphScope.THIS_NOTE,
                setOf(AREPAS, MENU),
                "Mix the flour. See Menu."
            ),
            Triple(
                state.scope,
                state.dots.map { it.path }.toSet(),
                state.preview?.snippet
            )
        )
    }

    @Test
    fun `depth two reaches the neighbors' neighbors`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))

        send(GraphIntent.OnDepthSelect(2))

        assertEquals(
            setOf(AREPAS, MENU, TASKS),
            viewModel.state.value.dots
                .map { it.path }
                .toSet()
        )
    }

    @Test
    fun `with no note it asks for one, and teaches nothing about links`() = runGraphTest {
        send(GraphIntent.OnOpen(null))

        val state = viewModel.state.value

        assertEquals(
            true to false,
            state.needsNote to state.isEmpty
        )

        assertEquals(emptyList(), state.dots)
    }

    // A build still running when the tab closed ended later, and kept the notes as they were before.
    @Test
    fun `notes changed while the tab is closed show when it opens, whatever was being built`() = runGraphTest {
        val added = RelativePath("Recipes/New.md")
        store.texts[added] = "See [[Arepas]]."
        send(GraphIntent.OnOpen(AREPAS))

        val reading = CompletableDeferred<Unit>()
        store.readGate = reading
        send(GraphIntent.OnNotesChange(listOf(AREPAS, MENU, added).map { entry(it.value) }))
        send(GraphIntent.OnShownChange(false))
        send(GraphIntent.OnNotesChange(listOf(AREPAS, MENU).map { entry(it.value) }))
        reading.complete(Unit)
        send(GraphIntent.OnShownChange(true))

        assertEquals(
            setOf(AREPAS, MENU),
            viewModel.state.value.dots
                .map { it.path }
                .toSet()
        )
    }

    // Review: a selected note in a folder left out read as no note selected.
    @Test
    fun `a note in a folder left out is not a missing note, and one deleted is`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))
        send(GraphIntent.OnFolderToggle("Recipes"))
        assertEquals(false, viewModel.state.value.needsNote)
        send(GraphIntent.OnFolderToggle("Recipes"))
        send(GraphIntent.OnNotesChange(listOf(MENU, TASKS).map { entry(it.value) }))
        assertEquals(true, viewModel.state.value.needsNote)
    }

    @Test
    fun `the whole vault is a choice, without orphans until asked`() = runGraphTest {
        send(GraphIntent.OnOpen(null))
        send(GraphIntent.OnScopeSelect(GraphScope.WHOLE_VAULT))

        val hidden = viewModel.state.value.dots
            .map { it.path }
            .toSet()

        send(GraphIntent.OnOrphansToggle)

        assertEquals(
            setOf(AREPAS, MENU, TASKS) to true,
            hidden to (
                LONE in viewModel.state.value.dots
                    .map { it.path }
            )
        )
    }

    @Test
    fun `choosing a note around another moves it to the center`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))

        send(GraphIntent.OnNoteSelect(MENU))

        val center = viewModel.state.value.dots
            .single { it.depth == 0 }

        assertEquals(
            MENU to 0f,
            center.path to center.x
        )
    }

    @Test
    fun `an arrow key walks to a connected note, and Enter and Esc open a note`() = runGraphTest {
        val effects = effectsOf(viewModel)

        send(GraphIntent.OnOpen(AREPAS))

        val menu = viewModel.state.value.dots
            .single { it.path == MENU }

        val direction = if (menu.y < 0f) GraphDirection.UP else GraphDirection.DOWN

        send(GraphIntent.OnMove(direction))
        send(GraphIntent.OnOpenSelected)
        send(GraphIntent.OnBack)

        assertEquals(
            listOf<GraphEffect>(
                GraphEffect.OpenNote(MENU),
                GraphEffect.OpenNote(AREPAS)
            ),
            effects
        )
    }

    @Test
    fun `Space hides the selected note's card, shown at first, and shows it again`() = runGraphTest {
        val shown = mutableListOf(viewModel.state.value.isInspectorOpen)
        send(GraphIntent.OnInspectorToggle)
        shown += viewModel.state.value.isInspectorOpen
        send(GraphIntent.OnInspectorToggle)
        shown += viewModel.state.value.isInspectorOpen

        assertEquals(
            listOf(true, false, true),
            shown
        )
    }

    // Review: a double click opened the note selected before it, as a double tap never selects.
    @Test
    fun `a double click opens the note clicked, not the one selected`() = runGraphTest {
        val effects = effectsOf(viewModel)

        send(GraphIntent.OnOpen(AREPAS))

        send(GraphIntent.OnNoteOpen(MENU))

        assertEquals(
            listOf<GraphEffect>(GraphEffect.OpenNote(MENU)),
            effects
        )
    }

    // Review: This note went back to the old center, while the panel showed the note selected on the vault.
    @Test
    fun `This note goes around the note selected on the vault`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))
        send(GraphIntent.OnScopeSelect(GraphScope.WHOLE_VAULT))
        send(GraphIntent.OnNoteSelect(TASKS))
        send(GraphIntent.OnScopeSelect(GraphScope.THIS_NOTE))
        assertEquals(TASKS, viewModel.state.value.center)
    }

    // Review: every autosave rebuilt the graph and ran its layout, with its tab closed.
    @Test
    fun `with its tab closed the graph does no work, and catches up when shown`() = runGraphTest {
        send(GraphIntent.OnShownChange(false))
        store.texts[LONE] = "Now see [[Menu]]."

        send(
            GraphIntent.OnNotesChange(
                listOf(AREPAS, MENU, TASKS, LONE).map { entry(it.value) }
            )
        )

        send(GraphIntent.OnOpen(LONE))

        assertEquals(
            emptyList(),
            viewModel.state.value.dots
                .filter { it.path == LONE }
        )

        send(GraphIntent.OnShownChange(true))

        assertEquals(
            true,
            viewModel.state.value.dots
                .any { it.path == LONE }
        )
    }

    @Test
    fun `a folder of the legend is left out and remembered`() = runGraphTest {
        store.texts[TASKS] = "Back to [[Menu]]."
        send(GraphIntent.OnScopeSelect(GraphScope.WHOLE_VAULT))

        send(GraphIntent.OnFolderToggle("Guides"))

        assertEquals(
            false to setOf("Guides"),
            (
                TASKS in viewModel.state.value.dots
                    .map { it.path }
            ) to preferences.kept.excludedFolders
        )
    }

    @Test
    fun `a note with no links teaches how to link`() = runGraphTest {
        send(GraphIntent.OnOpen(LONE))
        assertEquals(true, viewModel.state.value.isEmpty)
    }
}
