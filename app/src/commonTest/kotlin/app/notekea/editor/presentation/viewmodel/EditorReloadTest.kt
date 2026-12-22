package app.notekea.editor.presentation.viewmodel

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.PropertyIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

/** The open note read again from disk, or followed to a new path, found by the code review of 2026-12-11. */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalFoundationApi::class)
class EditorReloadTest : EditorViewModelTestBase() {
    @Test
    fun `an undo after a reload never brings back the text from before it, to save it over the change`() =
        runEditorTest {
            open(AREPAS)
            type("# Arepas\nTyped\n")
            autosave()
            changeOutside(SYNCED)

            viewModel.buffer.undoState.undo()
            Snapshot.sendApplyNotifications()
            autosave()

            assertEquals(
                SYNCED,
                store.texts[AREPAS]
            )
        }

    @Test
    fun `a reload keeps the cursor on the same text when lines come in above it`() = runEditorTest {
        open(AREPAS)
        viewModel.buffer.edit { selection = TextRange(2) }

        changeOutside("---\ntags: [recipe]\n---\nIntro\n# Arepas\n")

        assertEquals(
            TextRange("Intro\n# ".length),
            viewModel.buffer.selection
        )
    }

    @Test
    fun `YAML typed in the properties' source and not written yet makes an outside change ask`() = runEditorTest {
        open(AREPAS)
        advanceTimeBy(HALF_SECOND_MILLIS)

        viewModel.onIntent(
            PropertyIntent.OnSourceEdit(AREPAS, "tags: [done]")
        )

        // Seen at the next check, before the typed YAML's own write is due.
        changeOutside(TAGGED_OUTSIDE)

        assertEquals(
            true to TAGGED_OUTSIDE,
            viewModel.state.value.hasConflict to store.texts[AREPAS]
        )
    }

    @Test
    fun `a note moved while a save to its old path runs is not taken for deleted`() = runEditorTest {
        open(AREPAS)
        type("# Arepas\nMine\n")
        val slowDisk = CompletableDeferred<Unit>()
        store.readGate = slowDisk
        autosave()

        store
            .texts
            .remove(AREPAS)
            ?.let { store.texts[MOVED] = it }

        viewModel.onIntent(EditorIntent.OnNoteMoved(MOVED))
        runCurrent()
        slowDisk.complete(Unit)
        store.readGate = null
        runCurrent()
        type("# Arepas\nMine, again\n")
        autosave()

        assertEquals(
            false to "---\ntags: [recipe]\n---\n# Arepas\nMine, again\n",
            viewModel.state.value.isDeleted to store.texts[MOVED]
        )
    }

    private fun TestScope.autosave() {
        advanceTimeBy(SECOND_MILLIS + 1)
        runCurrent()
    }

    companion object {
        private const val SYNCED = "---\ntags: [recipe]\n---\n# Arepas\nTyped\nSynced\n"
        private const val TAGGED_OUTSIDE = "---\ntags: [recipe, synced]\n---\n# Arepas\n"
        private val MOVED = RelativePath("Recipes/Moved.md")
    }
}
