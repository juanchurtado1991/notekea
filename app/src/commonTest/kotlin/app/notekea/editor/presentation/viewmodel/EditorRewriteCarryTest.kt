package app.notekea.editor.presentation.viewmodel

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.snapshots.Snapshot
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.PropertyIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notekea rewrites the open note while it holds unsaved edits. */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalFoundationApi::class)
class EditorRewriteCarryTest : EditorViewModelTestBase() {
    // The edits were rebased onto the rewritten file as they were, so their save wrote the old link back.
    @Test
    fun `a rewrite of the text the edits were made on is made on them too, and the save keeps both`() =
        runViewModelTest(::viewModel) {
            store.texts[AREPAS] = ORIGINAL
            open(AREPAS)
            type("# Arepas, mine\n\nSee [[Menu]].\n")

            rewrite()

            assertEquals(
                "# Arepas, mine\n\nSee [[Dinner]].\n",
                viewModel.buffer.text.toString()
            )

            autosave()

            assertEquals(
                false to "$HEADER# Arepas, mine\n\nSee [[Dinner]].\n",
                viewModel.state.value.hasConflict to store.texts[AREPAS]
            )
        }

    // An undo brought back the text typed over the old file, and its save put the old link in the file again.
    @Test
    fun `an undo after a rewrite carried under the edits never brings the old link back`() =
        runViewModelTest(::viewModel) {
            store.texts[AREPAS] = ORIGINAL
            open(AREPAS)
            type("# Arepas, mine\n\nSee [[Menu]].\n")
            rewrite()
            Snapshot.sendApplyNotifications()
            autosave()

            viewModel.buffer.undoState.undo()
            Snapshot.sendApplyNotifications()
            runCurrent()
            autosave()

            assertEquals(
                "$HEADER# Arepas, mine\n\nSee [[Dinner]].\n",
                store.texts[AREPAS]
            )
        }

    @Test
    fun `the edits can still be undone after a rewrite of the properties alone`() = runViewModelTest(::viewModel) {
        store.texts[AREPAS] = ORIGINAL
        open(AREPAS)
        type("# Arepas, mine\n\nSee [[Menu]].\n")

        rewrite(ORIGINAL.replace("recipe", "dinner"))
        viewModel.buffer.undoState.undo()

        assertEquals("# Arepas\n\nSee [[Menu]].\n", viewModel.buffer.text.toString())
    }

    @Test
    fun `an edit to the rewritten link asks, keeping both the edit and the rewrite`() = runViewModelTest(::viewModel) {
        store.texts[AREPAS] = ORIGINAL
        open(AREPAS)
        type("# Arepas\n\nSee [[Menus]].\n")

        rewrite()
        autosave()

        assertEquals(
            Triple(true, "# Arepas\n\nSee [[Menus]].\n", REWRITTEN),
            Triple(
                viewModel.state.value.hasConflict,
                viewModel.buffer.text.toString(),
                store.texts[AREPAS]
            )
        )
    }

    @Test
    fun `an outside change not seen before the rewrite is kept too, with the edits on both`() =
        runViewModelTest(::viewModel) {
            store.texts[AREPAS] = ORIGINAL
            open(AREPAS)
            type("# Arepas, mine\n\nSee [[Menu]].\n")

            rewrite("${REWRITTEN}Theirs.\n")
            autosave()

            assertEquals(
                false to "$HEADER# Arepas, mine\n\nSee [[Dinner]].\nTheirs.\n",
                viewModel.state.value.hasConflict to store.texts[AREPAS]
            )
        }

    @Test
    fun `an outside change to the edited line, not seen before the rewrite, asks`() = runViewModelTest(::viewModel) {
        val theirs = "$HEADER# Arepas, theirs\n\nSee [[Dinner]].\n"
        store.texts[AREPAS] = ORIGINAL
        open(AREPAS)
        type("# Arepas, mine\n\nSee [[Menu]].\n")

        rewrite(theirs)
        autosave()

        assertEquals(
            Triple(true, "# Arepas, mine\n\nSee [[Menu]].\n", theirs),
            Triple(
                viewModel.state.value.hasConflict,
                viewModel.buffer.text.toString(),
                store.texts[AREPAS]
            )
        )
    }

    @Test
    fun `a rewrite of the properties asks while typed YAML waits to be written`() = runViewModelTest(::viewModel) {
        val theirs = ORIGINAL.replace("recipe", "dinner")
        store.texts[AREPAS] = ORIGINAL
        open(AREPAS)
        viewModel.onIntent(PropertyIntent.OnSourceEdit(AREPAS, "tags: [mine]"))

        rewrite(theirs)
        autosave()

        assertEquals(
            Triple(true, "tags: [mine]", theirs),
            Triple(
                viewModel.state.value.hasConflict,
                viewModel.state.value.propertiesSource,
                store.texts[AREPAS]
            )
        )
    }

    private fun TestScope.rewrite(text: String = REWRITTEN) {
        store.texts[AREPAS] = text
        viewModel.onIntent(EditorIntent.OnNoteRewritten(AREPAS))
        runCurrent()
    }

    companion object {
        private const val HEADER = "---\ntags: [recipe]\n---\n"
        private const val ORIGINAL = "$HEADER# Arepas\n\nSee [[Menu]].\n"
        private const val REWRITTEN = "$HEADER# Arepas\n\nSee [[Dinner]].\n"
    }
}
