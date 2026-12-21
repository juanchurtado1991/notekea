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
            open(path = AREPAS)
            type(text = "# Arepas\nTyped\n")
            autosave()
            changeOutside(text = SYNCED)

            viewModel.buffer.undoState.undo()
            Snapshot.sendApplyNotifications()
            autosave()

            assertEquals(
                expected = SYNCED,
                actual = store.texts[AREPAS]
            )
        }

    @Test
    fun `a reload keeps the cursor on the same text when lines come in above it`() = runEditorTest {
        open(path = AREPAS)
        viewModel.buffer.edit { selection = TextRange(index = 2) }

        changeOutside(text = "---\ntags: [recipe]\n---\nIntro\n# Arepas\n")

        assertEquals(
            expected = TextRange(index = "Intro\n# ".length),
            actual = viewModel.buffer.selection
        )
    }

    @Test
    fun `YAML typed in the properties' source and not written yet makes an outside change ask`() =
        runEditorTest {
            open(path = AREPAS)
            advanceTimeBy(delayTimeMillis = HALF_SECOND_MILLIS)

            viewModel.onIntent(
                intent = PropertyIntent.OnSourceEdit(path = AREPAS, yaml = "tags: [done]")
            )

            // Seen at the next check, before the typed YAML's own write is due.
            changeOutside(text = TAGGED_OUTSIDE)

            assertEquals(
                expected = true to TAGGED_OUTSIDE,
                actual = viewModel.state.value.hasConflict to store.texts[AREPAS]
            )
        }

    @Test
    fun `a note moved while a save to its old path runs is not taken for deleted`() =
        runEditorTest {
            open(path = AREPAS)
            type(text = "# Arepas\nMine\n")
            val slowDisk = CompletableDeferred<Unit>()
            store.readGate = slowDisk
            autosave()

            store
                .texts
                .remove(key = AREPAS)
                ?.let { store.texts[MOVED] = it }

            viewModel.onIntent(intent = EditorIntent.OnNoteMoved(path = MOVED))
            runCurrent()
            slowDisk.complete(value = Unit)
            store.readGate = null
            runCurrent()
            type(text = "# Arepas\nMine, again\n")
            autosave()

            assertEquals(
                expected = false to "---\ntags: [recipe]\n---\n# Arepas\nMine, again\n",
                actual = viewModel.state.value.isDeleted to store.texts[MOVED]
            )
        }

    private fun TestScope.autosave() {
        advanceTimeBy(delayTimeMillis = SECOND_MILLIS + 1)
        runCurrent()
    }

    companion object {
        private const val SYNCED = "---\ntags: [recipe]\n---\n# Arepas\nTyped\nSynced\n"
        private const val TAGGED_OUTSIDE = "---\ntags: [recipe, synced]\n---\n# Arepas\n"
        private val MOVED = RelativePath(value = "Recipes/Moved.md")
    }
}
