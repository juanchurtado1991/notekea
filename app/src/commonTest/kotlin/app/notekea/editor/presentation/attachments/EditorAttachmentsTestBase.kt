package app.notekea.editor.presentation.attachments

import androidx.compose.runtime.snapshots.Snapshot
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.viewmodel.EditorViewModels
import app.notekea.editor.presentation.viewmodel.sendAndSettle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.io.encoding.Base64
import kotlin.test.BeforeTest

/** An editor over an in-memory vault that holds a real PNG and a PDF, and the steps its attachment tests take. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class EditorAttachmentsTestBase : ViewModelTestBase() {
    protected val fixture = EditorViewModels(testDispatcher)
    protected val viewModel by lazy { fixture.create() }
    protected val png = Base64.decode(PNG_BASE64)

    @BeforeTest
    fun setUp() {
        fixture.attachmentStore.contents[RelativePath("attachments/plate.png")] = png
        fixture.attachmentStore.contents[RelativePath("Recipes/menu.pdf")] = PDF
        fixture.attachmentStore.contents[RelativePath("attachments/Arepas.mp4")] = PDF
        fixture.attachmentStore.contents[RelativePath("attachments/broken.png")] = PDF
    }

    protected fun TestScope.open(text: String) {
        fixture.putOnDisk(NOTE, text)
        send(EditorIntent.OnOpen(NOTE))
    }

    /** Types [text] over the body, then lets the attachments be read again. */
    protected fun TestScope.type(text: String) {
        viewModel.buffer.edit { replace(0, length, text) }
        Snapshot.sendApplyNotifications()
        advanceTimeBy(SETTLE_MILLIS)
        runCurrent()
    }

    /** Sends [intent], then lets the edits reach the ViewModel and the attachments be read again. */
    protected fun TestScope.send(intent: EditorIntent) = sendAndSettle(viewModel, intent)

    protected companion object {
        const val OUTSIDE = "/home/ana/Downloads/recipe.pdf"
        const val BIG_VIDEO = "/home/ana/Videos/trip.mov"
        const val SMALL_COPY = "/home/ana/.notekea/compressing/1/trip.mp4"
        const val PNG_BASE64 =
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII="
        const val SETTLE_MILLIS = 400L
        const val VIDEO_ID = "dQw4w9WgXcQ"

        // A 500 x 2 picture, wider than the default width of a new image.
        const val WIDE_PNG_BASE64 =
            "iVBORw0KGgoAAAANSUhEUgAAAfQAAAACCAIAAAAhCLltAAAAIElEQVR42u3QAREAAAQEMGQVViw9/rYI69sCIMwoAMjz4FkBMJDyS2EAAAAASUVORK5CYII="
        val NOTE = RelativePath("Recipes/Arepas.md")
        val PLAIN = RelativePath("Recipes/Pancakes.md")
        val PDF = byteArrayOf(37, 80, 68, 70)
    }
}
