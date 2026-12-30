package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.snapshots.Snapshot
import app.notekea.feature.editor.presentation.model.PropertyIntent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalFoundationApi::class)
class EditorSaveSplitTest : EditorViewModelTestBase() {
    @Test
    fun `frontmatter typed at the top of the text becomes the note's properties, written once`() =
        runViewModelTest(::viewModel) {
            putOnDisk(TASKS, "Plain\n")

            open(TASKS)
            type("---\ntitle: x\n---\nPlain\n")
            autosave()
            type("Plain, typed\n")
            autosave()

            assertEquals("---\ntitle: x\n---\nPlain, typed\n", store.texts[TASKS])
        }

    @Test
    fun `an undo after typed frontmatter becomes the properties does not write it twice`() =
        runViewModelTest(::viewModel) {
            putOnDisk(TASKS, "Plain\n")

            open(TASKS)
            type("---\ntitle: x\n---\nPlain\n")
            autosave()
            Snapshot.sendApplyNotifications()
            runCurrent()
            viewModel.buffer.undoState.undo()
            Snapshot.sendApplyNotifications()
            runCurrent()
            autosave()

            assertEquals("---\ntitle: x\n---\nPlain\n", store.texts[TASKS])
        }

    @Test
    fun `a delimiter typed in the properties' source keeps the lines after it in the note`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)

            viewModel.onIntent(PropertyIntent.OnSourceEdit(AREPAS, "tags: [recipe]\n---\nkept: yes"))

            autosave()
            Snapshot.sendApplyNotifications()
            runCurrent()
            type("${text()}More\n")
            autosave()

            assertEquals("---\ntags: [recipe]\n---\nkept: yes\n---\n# Arepas\nMore\n", store.texts[AREPAS])
        }

    @Test
    fun `an edit undone while the autosave writes is saved after all`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        val slowDisk = CompletableDeferred<Unit>()
        type("Changed\n")
        store.readGate = slowDisk
        autosave()

        type("# Arepas\n")
        slowDisk.complete(Unit)
        store.readGate = null
        runCurrent()
        autosave()

        assertEquals(AREPAS_TEXT, store.texts[AREPAS])
    }

    @Test
    fun `a windows note joined into one line keeps its windows line breaks`() = runViewModelTest(::viewModel) {
        putOnDisk(TASKS, "a\r\nb")

        open(TASKS)
        type("ab")
        autosave()
        type("ab\nc")
        autosave()

        assertEquals("ab\r\nc", store.texts[TASKS])
    }

    private fun text(): String = viewModel.buffer.text.toString()
}
