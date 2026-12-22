package app.notekea.editor.presentation.viewmodel

import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A rename whose link updates rewrite the open note itself, because it links to itself. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorSelfLinkRenameTest : EditorViewModelTestBase() {
    @BeforeTest
    fun fileFollowsMoves() {
        operations.onMove = { from, to ->
            store
                .texts
                .remove(from)
                ?.let { store.texts[to] = it }
        }

        store.texts[AREPAS] = SELF_LINK
    }

    @Test
    fun `the editor shows the rewritten link, and the next save is no conflict`() = runEditorTest {
        open(AREPAS)

        rename()

        assertEquals(
            "See [[Reina]].\n",
            viewModel.buffer.text.toString()
        )

        typeAndSave("See [[Reina]], typed.\n")

        assertEquals(
            false to "See [[Reina]], typed.\n",
            viewModel.state.value.hasConflict to store.texts[RENAMED]
        )
    }

    @Test
    fun `edits a save could not write stay on top of the rewritten file, with no conflict`() = runEditorTest {
        open(AREPAS)
        store.refused += AREPAS
        type("See [[Arepas]], mine.\n")

        rename()

        assertEquals(
            "See [[Reina]].\n",
            store.texts[RENAMED]
        )

        // The code review of 2026-12-11: the rename's link update is carried onto edits that do not touch it.
        assertEquals(
            "See [[Reina]], mine.\n",
            viewModel.buffer.text.toString()
        )

        typeAndSave("See [[Reina]], mine.\n")

        assertEquals(
            false to "See [[Reina]], mine.\n",
            viewModel.state.value.hasConflict to store.texts[RENAMED]
        )
    }

    // The code review of 2026-12-11: the buffer kept the old self-link, and the next autosave wrote it back.
    @Test
    fun `text typed while the rename runs keeps the rewritten link, and the save does not undo it`() = runEditorTest {
        open(AREPAS)

        operations.onMove = { from, to ->
            store
                .texts
                .remove(from)
                ?.let { store.texts[to] = it }

            viewModel.buffer.edit {
                replace(length, length, "Typed meanwhile.\n")
            }
        }

        rename()
        typeAndSave(viewModel.buffer.text.toString())

        assertEquals(
            "See [[Reina]].\nTyped meanwhile.\n",
            store.texts[RENAMED]
        )
    }

    @Test
    fun `a link update from the tree reaches the open note, whose next save is no conflict`() = runEditorTest {
        open(AREPAS)
        store.texts[AREPAS] = "See [[Reina]].\n"

        viewModel.onIntent(EditorIntent.OnNoteRewritten(AREPAS))
        runCurrent()
        typeAndSave("See [[Reina]], typed.\n")

        assertEquals(
            false to "See [[Reina]], typed.\n",
            viewModel.state.value.hasConflict to store.texts[AREPAS]
        )
    }

    @Test
    fun `a link update from the tree clears the conflict the watcher saw first`() = runEditorTest {
        open(AREPAS)
        type("See [[Arepas]], mine.\n")
        changeOutside("See [[Reina]].\n")

        viewModel.onIntent(EditorIntent.OnNoteRewritten(AREPAS))
        runCurrent()

        assertEquals(
            false to "See [[Arepas]], mine.\n",
            viewModel.state.value.hasConflict to viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `a link update from the tree keeps the question about an outside change that came first`() = runEditorTest {
        open(AREPAS)
        type("See [[Arepas]], mine.\n")
        changeOutside("Theirs, see [[Arepas]].\n")
        store.texts[AREPAS] = "Theirs, see [[Reina]].\n"

        viewModel.onIntent(EditorIntent.OnNoteRewritten(AREPAS))
        runCurrent()
        advanceTimeBy(SECOND_MILLIS + 1)
        runCurrent()

        assertEquals(
            true to "Theirs, see [[Reina]].\n",
            viewModel.state.value.hasConflict to store.texts[AREPAS]
        )
    }

    private fun TestScope.rename() {
        viewModel.onIntent(EditorIntent.OnTitleCommit("Reina"))
        runCurrent()
    }

    private fun TestScope.typeAndSave(text: String) {
        type(text)
        advanceTimeBy(SECOND_MILLIS + 1)
        runCurrent()
    }

    companion object {
        private const val SELF_LINK = "See [[Arepas]].\n"
        private val RENAMED = RelativePath("Recipes/Reina.md")
    }
}
