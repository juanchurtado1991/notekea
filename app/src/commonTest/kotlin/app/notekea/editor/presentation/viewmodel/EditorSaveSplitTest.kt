package app.notekea.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import app.notekea.editor.presentation.model.PropertyIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a save leaves behind: the file split again as it is read, and text that changed during the write. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorSaveSplitTest : EditorViewModelTestBase() {
    @Test
    fun `frontmatter typed at the top of the text becomes the note's properties, written once`() = runEditorTest {
        putOnDisk(TASKS, "Plain\n")

        open(TASKS)
        type("---\ntitle: x\n---\nPlain\n")
        autosave()
        type("Plain, typed\n")
        autosave()

        assertEquals(
            "---\ntitle: x\n---\nPlain, typed\n",
            store.texts[TASKS]
        )
    }

    @Test
    fun `a delimiter typed in the properties' source keeps the lines after it in the note`() = runEditorTest {
        open(AREPAS)

        viewModel.onIntent(
            PropertyIntent.OnSourceCommit(
                AREPAS,
                "tags: [recipe]\n---\nkept: yes"
            )
        )

        runCurrent()
        Snapshot.sendApplyNotifications()
        runCurrent()
        type("${text()}More\n")
        autosave()

        assertEquals(
            "---\ntags: [recipe]\n---\nkept: yes\n---\n# Arepas\nMore\n",
            store.texts[AREPAS]
        )
    }

    @Test
    fun `an edit undone while the autosave writes is saved after all`() = runEditorTest {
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

        assertEquals(
            AREPAS_TEXT,
            store.texts[AREPAS]
        )
    }

    // The code review of 2026-12-11: a body with no line break was read back as `\n`, and so was every later save.
    @Test
    fun `a windows note joined into one line keeps its windows line breaks`() = runEditorTest {
        putOnDisk(TASKS, "a\r\nb")

        open(TASKS)
        type("ab")
        autosave()
        type("ab\nc")
        autosave()

        assertEquals(
            "ab\r\nc",
            store.texts[TASKS]
        )
    }

    private fun TestScope.autosave() {
        advanceTimeBy(SECOND_MILLIS + 1)
        runCurrent()
    }

    private fun text(): String = viewModel.buffer.text.toString()
}
