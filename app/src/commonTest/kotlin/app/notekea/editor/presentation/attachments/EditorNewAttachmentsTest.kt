package app.notekea.editor.presentation.attachments

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.domain.CompressError
import app.notekea.editor.domain.CompressStep
import app.notekea.editor.domain.EmbedProblem
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.VideoCompression
import app.notekea.editor.presentation.viewmodel.EditorViewModels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.io.encoding.Base64
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Files pasted, dropped, picked, opened and located from the open note, over an in-memory vault. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorNewAttachmentsTest : EditorAttachmentsTestBase() {
    @Test
    fun `text pasted with windows line breaks goes in with plain ones, so a windows note saves them once`() =
        runViewModelTest(::viewModel) {
            open("Intro\r\n")

            viewModel.buffer.edit { selection = TextRange(length) }

            fixture.clipboard.text = "One\r\nTwo\r\n"

            send(EditorIntent.OnPaste)
            send(EditorIntent.OnSaveShortcut)

            assertEquals(
                "Intro\nOne\nTwo\n",
                viewModel.buffer.text.toString()
            )

            assertEquals(
                "Intro\r\nOne\r\nTwo\r\n",
                fixture.store.texts[NOTE]
            )
        }

    @Test
    fun `a pasted image is saved as Obsidian names it and embedded on its own line, pasted text goes in as text`() =
        runViewModelTest(::viewModel) {
            open("Intro")

            viewModel.buffer.edit { selection = TextRange(length) }

            fixture.clipboard.image = png
            send(EditorIntent.OnPaste)
            fixture.clipboard.image = null
            fixture.clipboard.text = "More"
            send(EditorIntent.OnPaste)

            assertEquals(
                "Intro\n\n![[Pasted image 20261026143005.png|1]]\n\nMore",
                viewModel.buffer.text.toString()
            )

            assertEquals(
                true,
                RelativePath(value = "attachments/Pasted image 20261026143005.png") in
                    fixture.attachmentStore.contents
            )
        }

    // The developer's request of 2026-11-11 (#141): a pasted YouTube link becomes its card, titled once.
    @Test
    fun `a pasted YouTube link becomes its embed, titled by YouTube once, and its kept picture shows on the card`() =
        runViewModelTest(::viewModel) {
            fixture.youTube.titles["dQw4w9WgXcQ"] = "Cómo hacer [arepas]"
            fixture.youTube.pictures["dQw4w9WgXcQ"] = png
            open("Intro")
            viewModel.buffer.edit { selection = TextRange(length) }

            fixture.clipboard.text = "  https://youtu.be/dQw4w9WgXcQ \n"
            send(EditorIntent.OnPaste)

            assertEquals(
                listOf<Any?>(
                    "Intro\n\n![Cómo hacer  arepas](https://youtu.be/dQw4w9WgXcQ)\n\n",
                    listOf("dQw4w9WgXcQ"),
                    true
                ),
                listOf(
                    viewModel.buffer.text.toString(),
                    fixture.youTube.fetched,
                    (
                        viewModel.state.value.attachments
                            .single() as AttachmentView.YouTube
                    ).thumbnail != null
                )
            )
        }

    @Test
    fun `a new image gets a width to see and change, at most 400, and other files none`() =
        runViewModelTest(::viewModel) {
            open("")
            fixture.clipboard.image = Base64.decode(WIDE_PNG_BASE64)
            send(EditorIntent.OnPaste)

            assertEquals(
                "![[Pasted image 20261026143005.png|400]]\n\n",
                viewModel.buffer.text.toString()
            )
        }

    @Test
    fun `an image the clipboard cannot give is explained, and nothing is pasted`() = runViewModelTest(::viewModel) {
        open("Intro")
        fixture.clipboard.text = "stale text"
        fixture.clipboard.imageError = NotesError.ClipboardToolMissing("wl-clipboard")

        send(EditorIntent.OnPaste)

        assertEquals(
            "Intro" to NotesError.ClipboardToolMissing("wl-clipboard"),
            viewModel.buffer.text.toString() to viewModel.state.value.actionError
        )
    }

    @Test
    fun `dropped and picked files are copied in and embedded, a cancelled pick changes nothing`() =
        runViewModelTest(::viewModel) {
            open("")
            fixture.attachmentStore.outside[OUTSIDE] = PDF

            send(
                EditorIntent.OnFilesDrop(
                    listOf(OUTSIDE, "$VAULT/attachments/plate.png")
                )
            )

            send(EditorIntent.OnAttachmentPick)
            fixture.picker.picked = OUTSIDE

            viewModel.buffer.edit { selection = TextRange(length) }

            send(EditorIntent.OnAttachmentPick)

            assertEquals(
                "![[recipe.pdf]]\n![[plate.png|1]]\n\n![[recipe 1.pdf]]\n\n",
                viewModel.buffer.text.toString()
            )
        }

    // The developer's request of 2026-11-11 (#141): a video over GitHub's 100 MB is made smaller before it is attached.
    @Test
    fun `a video over 100 MB is attached as its smaller copy, a failed or cancelled one is not attached`() =
        runViewModelTest(::viewModel) {
            open("")
            fixture.attachmentStore.outside[BIG_VIDEO] = PDF
            fixture.attachmentStore.outside[SMALL_COPY] = PDF
            fixture.videos.sizes[BIG_VIDEO] = 300_000_000L

            fixture.videos.steps = listOf(
                CompressStep.Downloading(1f),
                CompressStep.Compressing(0.5f),
                CompressStep.Done(SMALL_COPY)
            )

            send(EditorIntent.OnFilesDrop(listOf(BIG_VIDEO)))

            val attached = viewModel.buffer.text.toString()

            fixture.videos.steps = listOf(CompressStep.Failed(CompressError.Failed))
            send(EditorIntent.OnFilesDrop(listOf(BIG_VIDEO)))
            val failed = viewModel.state.value.compressError

            fixture.videos.steps = listOf(CompressStep.Compressing(0.1f))
            fixture.videos.isStuck = true
            send(EditorIntent.OnFilesDrop(listOf(BIG_VIDEO)))
            val shown = viewModel.state.value.videoCompression
            send(EditorIntent.OnVideoCompressionCancel)

            assertEquals(
                listOf<Any?>(
                    "![[trip.mp4]]\n\n",
                    listOf(SMALL_COPY),
                    CompressError.Failed,
                    VideoCompression("trip.mov", fraction = 0.1f),
                    null,
                    "![[trip.mp4]]\n\n"
                ),
                listOf(
                    attached,
                    fixture.videos.discarded,
                    failed,
                    shown,
                    viewModel.state.value.videoCompression,
                    viewModel.buffer.text.toString()
                )
            )
        }

    @Test
    fun `a compression that breaks takes its progress away with it`() = runViewModelTest(::viewModel) {
        open("")
        fixture.videos.sizes[BIG_VIDEO] = 300_000_000L
        fixture.videos.steps = listOf(CompressStep.Compressing(0.1f))
        fixture.videos.failure = IllegalStateException("bug")

        send(EditorIntent.OnFilesDrop(listOf(BIG_VIDEO)))

        assertEquals(null, viewModel.state.value.videoCompression)
    }

    @Test
    fun `a file Notekea does not show opens with the system's app, and a failure is shown until dismissed`() =
        runViewModelTest(::viewModel) {
            open("![[menu.zip]]")
            val menu = RelativePath("Recipes/menu.zip")

            send(EditorIntent.OnAttachmentOpen(menu))
            fixture.opener.failure = NotesError.OpenFailed(menu.value)
            send(EditorIntent.OnAttachmentOpen(menu))
            val error = viewModel.state.value.actionError
            send(EditorIntent.OnActionErrorDismiss)

            assertEquals(
                Triple(listOf(menu), NotesError.OpenFailed(menu.value), null),
                Triple(
                    fixture.opener.opened.toList(),
                    error,
                    viewModel.state.value.actionError
                )
            )
        }

    // The developer's smoke of 2026-11-13: a PDF's chip opened its app, and a video played inside the note.
    @Test
    fun `a PDF and a video clicked in a note open in a tab of Notekea, not with their app`() =
        runViewModelTest(::viewModel) {
            open("![[menu.pdf]]")
            val effects = mutableListOf<EditorEffect>()

            val collecting = launch {
                viewModel.effects.collect { effects += it }
            }

            val menu = RelativePath("Recipes/menu.pdf")
            val trip = RelativePath("attachments/trip.mp4")
            send(EditorIntent.OnAttachmentOpen(menu))
            send(EditorIntent.OnAttachmentOpen(trip))
            collecting.cancel()

            assertEquals(
                listOf<Any>(
                    EditorEffect.OpenFile(menu),
                    EditorEffect.OpenFile(trip),
                    emptyList<RelativePath>()
                ),
                effects.filterIsInstance<EditorEffect.OpenFile>() + listOf(
                    fixture.opener.opened.toList()
                )
            )
        }

    @Test
    fun `locate takes the missing embed's place with the chosen file, copied in and keeping its width`() =
        runViewModelTest(::viewModel) {
            open("Before ![[gone.png|250]] after")
            fixture.attachmentStore.outside["/home/ana/Pictures/found.png"] = png
            fixture.picker.picked = "/home/ana/Pictures/found.png"

            send(
                EditorIntent.OnAttachmentLocate(
                    viewModel.state.value.attachments
                        .single()
                        .embed
                )
            )

            assertEquals(
                "Before ![[found.png|250]] after",
                viewModel.buffer.text.toString()
            )
        }
}
