package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.text.TextRange
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.file
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.PropertyIntent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalFoundationApi::class)
class EditorReloadTest : EditorViewModelTestBase() {
    @Test
    fun `an outside change undone outside stops asking, and what was typed is saved`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        type("# Arepas\nMine\n")
        changeOutside(TAGGED_OUTSIDE.replace("# Arepas", "# Outside"))
        val asked = viewModel.state.value.hasConflict

        changeOutside(AREPAS_TEXT, 2L)
        autosave()

        assertEquals(
            listOf(true, false, "---\ntags: [recipe]\n---\n# Arepas\nMine\n"),
            listOf(asked, viewModel.state.value.hasConflict, store.texts[AREPAS])
        )
    }

    @Test
    fun `typing without a pause is saved while it goes on, and once at its end`() = runViewModelTest(::viewModel) {
        open(AREPAS)

        val lengths = (1..HALF_SECONDS).map { count ->
            type("# Arepas\n" + "a".repeat(count))
            advanceTimeBy(HALF_SECOND_MILLIS)
            store.texts.getValue(AREPAS).length
        }

        autosave()

        assertEquals(
            listOf(true, 2, AREPAS_TEXT + "a".repeat(HALF_SECONDS)),
            listOf(lengths.first() == AREPAS_TEXT.length, lengths.distinct().size, store.texts[AREPAS])
        )
    }

    @Test
    fun `an undo after a reload never brings back the text from before it, to save it over the change`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            type("# Arepas\nTyped\n")
            autosave()
            changeOutside(SYNCED)

            viewModel.buffer.undoState.undo()
            Snapshot.sendApplyNotifications()
            autosave()

            assertEquals(SYNCED, store.texts[AREPAS])
        }

    @Test
    fun `a reload keeps the cursor on the same text when lines come in above it`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        viewModel.buffer.edit { selection = TextRange(2) }

        changeOutside("---\ntags: [recipe]\n---\nIntro\n# Arepas\n")

        assertEquals(TextRange("Intro\n# ".length), viewModel.buffer.selection)
    }

    @Test
    fun `YAML typed in the properties' source and not written yet makes an outside change ask`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            advanceTimeBy(HALF_SECOND_MILLIS)

            viewModel.onIntent(PropertyIntent.OnSourceEdit(AREPAS, "tags: [done]"))

            changeOutside(TAGGED_OUTSIDE)

            assertEquals(true to TAGGED_OUTSIDE, viewModel.state.value.hasConflict to store.texts[AREPAS])
        }

    @Test
    fun `a note moved while a save to its old path runs is not taken for deleted`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        type("# Arepas\nMine\n")
        val slowDisk = CompletableDeferred<Unit>()
        store.readGate = slowDisk
        autosave()

        store
            .texts
            .remove(AREPAS)
            ?.let { store.texts[MOVED] = it }

        viewModel.onIntent(EditorIntent.OnNoteMoved(AREPAS, MOVED))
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

    @Test
    fun `a move is of the note open when its turn comes, not of the one opened before it`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            type("# Arepas\nMine\n")
            val slowDisk = CompletableDeferred<Unit>()
            store.readGate = slowDisk
            viewModel.onIntent(EditorIntent.OnSaveShortcut)
            viewModel.onIntent(EditorIntent.OnOpen(WELCOME))
            moveOnDisk(AREPAS, MOVED)
            viewModel.onIntent(EditorIntent.OnNoteMoved(AREPAS, MOVED))
            runCurrent()
            slowDisk.complete(Unit)
            store.readGate = null
            runCurrent()

            assertEquals(WELCOME to "# Welcome\n", viewModel.state.value.notePath to viewModel.buffer.text.toString())
        }

    @Test
    fun `two moves waiting for the same save are both followed, a folder's too`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        type("# Arepas\nMine\n")
        val slowDisk = CompletableDeferred<Unit>()
        store.readGate = slowDisk
        viewModel.onIntent(EditorIntent.OnSaveShortcut)
        runCurrent()
        val last = RelativePath("Food/Moved.md")
        moveOnDisk(AREPAS, last)

        viewModel.onIntent(EditorIntent.OnNoteMoved(AREPAS, MOVED))
        viewModel.onIntent(EditorIntent.OnNoteMoved(RelativePath("Recipes"), RelativePath("Food")))
        runCurrent()
        slowDisk.complete(Unit)
        store.readGate = null
        runCurrent()
        autosave()

        assertEquals(
            last to "---\ntags: [recipe]\n---\n# Arepas\nMine\n",
            viewModel.state.value.notePath to store.texts[last]
        )
    }

    private fun moveOnDisk(from: RelativePath, to: RelativePath) {
        store.texts[to] = store.texts.remove(from).orEmpty()
        scanner.files.remove(from)
        scanner.addNote(file(to.value))
    }

    companion object {
        private const val HALF_SECONDS = 14
        private const val SYNCED = "---\ntags: [recipe]\n---\n# Arepas\nTyped\nSynced\n"
        private const val TAGGED_OUTSIDE = "---\ntags: [recipe, synced]\n---\n# Arepas\n"
        private val MOVED = RelativePath("Recipes/Moved.md")
    }
}
