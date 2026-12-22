package app.notekea.graph.presentation

import app.notekea.core.presentation.effectsOf
import app.notekea.graph.presentation.model.GraphEffect
import app.notekea.graph.presentation.model.GraphIntent
import app.notekea.graph.presentation.model.GraphScope
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals

/** The graph tab: finding a note, and linking notes close in meaning. */
class GraphSearchAndLinkTest : GraphViewModelFixture() {

    // Review: a note open in an editor went on with its old text, and the next save was a conflict.
    @Test
    fun `Link and Undo tell the editors the note changed`() = runGraphTest {
        val effects = effectsOf(viewModel)

        send(GraphIntent.OnOpen(AREPAS))
        val text = store.texts.getValue(AREPAS)

        send(GraphIntent.OnLink(TASKS))
        send(GraphIntent.OnLinkUndo)

        // Each starts from the text the one before left, so an editor with unsaved edits can make it too.
        assertEquals(
            listOf<GraphEffect>(
                GraphEffect.NoteRewritten(AREPAS, text),
                GraphEffect.NoteRewritten(AREPAS, "$text\n\n[[Tasks]]\n")
            ),
            effects
        )
    }

    // Review: a quick second click wrote the link twice, and Undo took back one.
    @Test
    fun `a second click on Link while the first runs writes nothing more`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))
        val text = store.texts[AREPAS]

        viewModel.onIntent(GraphIntent.OnLink(TASKS))
        send(GraphIntent.OnLink(TASKS))

        assertEquals(
            "$text\n\n[[Tasks]]\n",
            store.texts[AREPAS]
        )
    }

    @Test
    fun `a match brings its own graph from the whole vault, and the next one too`() = runGraphTest {
        send(GraphIntent.OnScopeSelect(GraphScope.WHOLE_VAULT))
        send(GraphIntent.OnSearchOpen)
        send(GraphIntent.OnQueryChange("a"))

        val first = viewModel.state.value.matches
            .first()

        send(GraphIntent.OnMatchStep(true))
        val found = viewModel.state.value

        assertEquals(
            listOf(GraphScope.THIS_NOTE, first, first),
            listOf(found.scope, found.center, found.selected)
        )

        send(GraphIntent.OnMatchStep(false))
        send(GraphIntent.OnSearchClose)
        val state = viewModel.state.value

        assertEquals(
            Triple(false, "", 2),
            Triple(state.isSearching, state.query, state.reveals)
        )

        assertEquals(emptyList(), state.matches)
    }

    @Test
    fun `with no note, search finds any note and goes to its graph`() = runGraphTest {
        send(GraphIntent.OnOpen(null))
        send(GraphIntent.OnQueryChange("tasks"))

        assertEquals(listOf(TASKS), viewModel.state.value.matches)

        send(GraphIntent.OnMatchStep(true))

        val state = viewModel.state.value

        assertEquals(
            TASKS to false,
            state.center to state.needsNote
        )
    }

    // Review: with one match, Enter did nothing once the map had been dragged away.
    @Test
    fun `Enter on a single match moves the map to it every time`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))
        send(GraphIntent.OnQueryChange("tasks"))
        send(GraphIntent.OnMatchStep(true))
        send(GraphIntent.OnMatchStep(true))
        assertEquals(2, viewModel.state.value.reveals)
    }

    @Test
    fun `a search with nothing found goes nowhere`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))
        send(GraphIntent.OnQueryChange("zzz"))
        send(GraphIntent.OnMatchStep(true))
        assertEquals(AREPAS, viewModel.state.value.center)
    }

    @Test
    fun `Link joins the notes at once, and Undo takes it back`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))
        val text = store.texts[AREPAS]

        send(GraphIntent.OnLink(TASKS))

        assertEquals(
            "$text\n\n[[Tasks]]\n",
            store.texts[AREPAS]
        )

        assertEquals(TASKS, viewModel.state.value.linked)

        assertEquals(
            true,
            viewModel.state.value.dots
                .any { it.path == TASKS }
        )

        send(GraphIntent.OnLinkUndo)

        assertEquals(
            text,
            store.texts[AREPAS]
        )

        assertEquals(
            false,
            viewModel.state.value.dots
                .any { it.path == TASKS }
        )
    }

    @Test
    fun `Undo leaves a note edited since then alone, and says so`() = runGraphTest {
        send(GraphIntent.OnOpen(AREPAS))
        send(GraphIntent.OnLink(TASKS))
        store.texts[AREPAS] = "Edited meanwhile."

        send(GraphIntent.OnLinkUndo)

        assertEquals(
            "Edited meanwhile.",
            store.texts[AREPAS]
        )

        assertEquals(true, viewModel.state.value.linkFailed)
    }

    @Test
    fun `the inspector suggests notes close in meaning that no link joins yet`() = runGraphTest(
        {
            store.texts[TASKS] = SAME_MEANING
            store.texts[LONE] = SAME_MEANING
            store.texts[MENU] = "$SAME_MEANING [[Tasks]]"
        }
    ) {
        indexed(listOf(TASKS, LONE, MENU))
        send(GraphIntent.OnScopeSelect(GraphScope.WHOLE_VAULT))
        send(GraphIntent.OnNoteSelect(TASKS))
        assertEquals(
            listOf(LONE),
            viewModel.state.value.preview
                ?.suggested
        )
    }

    // Review: a note of a folder left out of the graph was offered, and Link joined it out of sight.
    @Test
    fun `no note of a folder left out is suggested`() = runGraphTest(
        {
            store.texts[TASKS] = SAME_MEANING
            store.texts[MENU] = SAME_MEANING
        }
    ) {
        indexed(listOf(TASKS, MENU))
        send(GraphIntent.OnScopeSelect(GraphScope.WHOLE_VAULT))
        send(GraphIntent.OnFolderToggle("Recipes"))
        send(GraphIntent.OnNoteSelect(TASKS))
        assertEquals(
            emptyList(),
            viewModel.state.value.preview
                ?.suggested
        )
    }
}
