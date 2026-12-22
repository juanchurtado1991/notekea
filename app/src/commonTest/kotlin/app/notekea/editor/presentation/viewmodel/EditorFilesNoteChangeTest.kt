package app.notekea.editor.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import app.notekea.core.domain.files.FileLimits
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.editor.domain.CompressStep
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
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
        fixture.putOnDisk(FIRST, "![[gone.png]]\n")
        fixture.putOnDisk(SECOND, "![[gone.png]]\n")
        fixture.attachmentStore.outside[OUTSIDE] = BYTES
    }

    @Test
    fun `text pasted while another note opens is dropped`() = runViewModelTest(::viewModel) {
        open(FIRST)
        fixture.clipboard.text = "pasted"

        viewModel.onIntent(EditorIntent.OnPaste)
        open(SECOND)
        settleEditor(SETTLE_MILLIS)

        assertEquals(
            "![[gone.png]]\n",
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `an image pasted while another note opens is not embedded in it`() = runViewModelTest(::viewModel) {
        open(FIRST)
        fixture.clipboard.image = BYTES

        viewModel.onIntent(EditorIntent.OnPaste)
        open(SECOND)
        settleEditor(SETTLE_MILLIS)

        assertEquals(
            "![[gone.png]]\n",
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `a file dropped and copied while another note opens stays attached, with no embed in that note`() =
        runViewModelTest(::viewModel) {
            open(FIRST)
            val copied = CompletableDeferred<Unit>()
            fixture.attachmentStore.copied = copied

            viewModel.onIntent(EditorIntent.OnFilesDrop(listOf(OUTSIDE)))
            runCurrent()
            open(SECOND)
            copied.complete(Unit)
            settleEditor(SETTLE_MILLIS)

            assertEquals(
                "![[gone.png]]\n",
                viewModel.buffer.text.toString()
            )

            assertEquals(1, fixture.attachmentStore.contents.size)
        }

    @Test
    fun `a vault closed while a compressed video is copied in leaves no copy behind`() = runViewModelTest(::viewModel) {
        fixture.videos.sizes[VIDEO] = FileLimits.MAX_SYNCED_BYTES + 1
        fixture.videos.steps = listOf(CompressStep.Done(SMALL_VIDEO))
        fixture.attachmentStore.copied = CompletableDeferred()
        open(FIRST)
        viewModel.onIntent(EditorIntent.OnFilesDrop(listOf(VIDEO)))
        settleEditor(SETTLE_MILLIS)

        viewModel.viewModelScope.cancel()
        runCurrent()

        assertEquals(listOf(SMALL_VIDEO), fixture.videos.discarded)
    }

    @Test
    fun `a file picked while another note opens is not embedded in it`() = runViewModelTest(::viewModel) {
        open(FIRST)
        val closes = CompletableDeferred<Unit>()
        fixture.picker.closes = closes
        fixture.picker.picked = OUTSIDE

        viewModel.onIntent(EditorIntent.OnAttachmentPick)
        runCurrent()
        open(SECOND)
        closes.complete(Unit)
        settleEditor(SETTLE_MILLIS)

        assertEquals(
            "![[gone.png]]\n",
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `a file located while another note opens does not replace the same embed there`() =
        runViewModelTest(::viewModel) {
            open(FIRST)
            settleEditor(SETTLE_MILLIS)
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
            settleEditor(SETTLE_MILLIS)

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
    companion object {
        private const val OUTSIDE = "/home/ana/Downloads/recipe.pdf"
        private const val SETTLE_MILLIS = 200L
        private const val SMALL_VIDEO = "/work/copy/clip.mp4"
        private const val VIDEO = "/home/ana/Videos/clip.mov"
        private val BYTES = byteArrayOf(1, 2, 3)
        private val FIRST = RelativePath("First.md")
        private val SECOND = RelativePath("Second.md")
    }
}
