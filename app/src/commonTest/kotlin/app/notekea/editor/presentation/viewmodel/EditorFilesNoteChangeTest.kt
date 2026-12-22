package app.notekea.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.viewModelScope
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Another note opening while a paste, a picker or a copy runs: what they bring never lands in it. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorFilesNoteChangeTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(
        testDispatcher,
        StandardTestDispatcher(testDispatcher.scheduler)
    )
    private val viewModel by lazy { fixture.create() }

    @BeforeTest
    fun setUp() {
        putOnDisk(FIRST, "![[gone.png]]\n")
        putOnDisk(SECOND, "![[gone.png]]\n")
        fixture.attachmentStore.outside[OUTSIDE] = BYTES
    }

    @Test
    fun `text pasted while another note opens is dropped`() = runFilesTest {
        open(FIRST)
        fixture.clipboard.text = "pasted"

        viewModel.onIntent(EditorIntent.OnPaste)
        open(SECOND)
        settle()

        assertEquals(
            "![[gone.png]]\n",
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `an image pasted while another note opens is not embedded in it`() = runFilesTest {
        open(FIRST)
        fixture.clipboard.image = BYTES

        viewModel.onIntent(EditorIntent.OnPaste)
        open(SECOND)
        settle()

        assertEquals(
            "![[gone.png]]\n",
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `a file dropped and copied while another note opens stays attached, with no embed in that note`() =
        runFilesTest {
            open(FIRST)
            val copied = CompletableDeferred<Unit>()
            fixture.attachmentStore.copied = copied

            viewModel.onIntent(EditorIntent.OnFilesDrop(listOf(OUTSIDE)))
            runCurrent()
            open(SECOND)
            copied.complete(Unit)
            settle()

            assertEquals(
                "![[gone.png]]\n",
                viewModel.buffer.text.toString()
            )

            assertEquals(1, fixture.attachmentStore.contents.size)
        }

    @Test
    fun `a file picked while another note opens is not embedded in it`() = runFilesTest {
        open(FIRST)
        val closes = CompletableDeferred<Unit>()
        fixture.picker.closes = closes
        fixture.picker.picked = OUTSIDE

        viewModel.onIntent(EditorIntent.OnAttachmentPick)
        runCurrent()
        open(SECOND)
        closes.complete(Unit)
        settle()

        assertEquals(
            "![[gone.png]]\n",
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `a file located while another note opens does not replace the same embed there`() = runFilesTest {
        open(FIRST)
        settle()
        val closes = CompletableDeferred<Unit>()
        fixture.picker.closes = closes
        fixture.picker.picked = OUTSIDE

        val embed = viewModel.state.value.attachments
            .single()
            .embed

        viewModel.onIntent(EditorIntent.OnAttachmentLocate(embed))
        runCurrent()
        open(SECOND)
        closes.complete(Unit)
        settle()

        assertEquals(
            "![[gone.png]]\n",
            viewModel.buffer.text.toString()
        )
    }

    private fun TestScope.open(path: RelativePath) {
        viewModel.onIntent(EditorIntent.OnOpen(path))
        runCurrent()
    }

    /** Lets everything still running end, and the edits reach the ViewModel. */
    private fun TestScope.settle() {
        runCurrent()
        Snapshot.sendApplyNotifications()
        testScheduler.advanceTimeBy(SETTLE_MILLIS)
        runCurrent()
    }

    private fun putOnDisk(path: RelativePath, text: String) {
        fixture.store.texts[path] = text
        fixture.scanner.addNote(file(path.value))
        fixture.operations.existing += path
    }

    private fun runFilesTest(body: suspend TestScope.() -> Unit) = runTest(
        testDispatcher
    ) {
        try {
            body()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    companion object {
        private const val OUTSIDE = "/home/ana/Downloads/recipe.pdf"
        private const val SETTLE_MILLIS = 200L
        private val BYTES = byteArrayOf(1, 2, 3)
        private val FIRST = RelativePath("First.md")
        private val SECOND = RelativePath("Second.md")
    }
}
