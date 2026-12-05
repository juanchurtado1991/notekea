package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.context.AttachedFile
import app.notekea.chat.presentation.model.AttachProblem
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.documents.domain.DocumentText
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A file dropped on the chat: read whole from its folder and shown above the field, its text carried by the next
 * request only; a kind Notekea cannot read, or a file that fails, says so and attaches nothing.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatAttachingTest : ViewModelTestBase() {
    private val reader = RecordingReader()

    @Test
    fun aDroppedDocumentIsReadFromItsFolderAndShown() = runTest {
        val viewModel = dropped(path = "/home/ana/Clase.pdf")
        val shown = AttachedFile(name = "Clase.pdf", text = TEXT, words = 6, isCut = false)
        assertEquals(expected = listOf("/home/ana/|Clase.pdf|PDF"), actual = reader.reads)
        assertEquals(expected = shown, actual = viewModel.state.value.attached)
    }

    @Test
    fun theNextRequestCarriesTheTextOnceAndLetsItGo() = runTest {
        val viewModel = dropped(path = "/home/ana/Clase.pdf")
        asked(viewModel = viewModel, question = "Crea una nota con esto")
        asked(viewModel = viewModel, question = "Gracias")
        val tasks = listOf("Crea una nota con esto\n\n$TEXT", "Gracias")
        assertEquals(expected = tasks, actual = tasksOf(viewModel = viewModel))
        assertNull(actual = viewModel.state.value.attached)
    }

    @Test
    fun anActionOfTheCardAsksWithTheText() = runTest {
        val viewModel = dropped(path = "/home/ana/Clase.pdf")
        viewModel.onIntent(intent = ChatIntent.OnAttachedAsk(request = "Resume este archivo"))
        advanceUntilIdle()
        val asked = "Resume este archivo\n\n$TEXT"
        assertEquals(expected = listOf(asked), actual = tasksOf(viewModel = viewModel))
    }

    @Test
    fun aDroppedNoteIsReadAsPlainText() = runTest {
        val viewModel = dropped(path = "C:\\Notas\\Ideas.md")
        assertEquals(expected = listOf("C:/Notas/|Ideas.md|TEXT"), actual = reader.reads)
        assertEquals(expected = "Ideas.md", actual = viewModel.state.value.attached?.name)
    }

    @Test
    fun aKindNotekeaCannotReadAttachesNothing() = runTest {
        val viewModel = dropped(path = "/home/ana/fotos.zip")
        val problem = viewModel.state.value.attachProblem
        assertTrue(actual = reader.reads.isEmpty())
        assertEquals(expected = AttachProblem.UNSUPPORTED, actual = problem)
        assertNull(actual = viewModel.state.value.attached)
    }

    @Test
    fun aFileThatFailsSaysSo() = runTest {
        val viewModel = dropped(path = "/home/ana/Escaneo.pdf")
        val problem = viewModel.state.value.attachProblem
        assertEquals(expected = AttachProblem.UNREADABLE, actual = problem)
        assertNull(actual = viewModel.state.value.attached)
    }

    @Test
    fun removedTheRequestGoesAlone() = runTest {
        val viewModel = dropped(path = "/home/ana/Clase.pdf")
        viewModel.onIntent(intent = ChatIntent.OnAttachedRemove)
        viewModel.onIntent(intent = ChatIntent.OnAttachedAsk(request = "Resume este archivo"))
        asked(viewModel = viewModel, question = "Hola")
        assertEquals(expected = listOf("Hola"), actual = tasksOf(viewModel = viewModel))
    }

    @Test
    fun aFileAtADrivesRootIsReadFromTheRoot() = runTest {
        dropped(path = "C:\\Clase.pdf")
        assertEquals(expected = listOf("C:/|Clase.pdf|PDF"), actual = reader.reads)
    }

    @Test
    fun ofSeveralFilesTheFirstReadableIsTakenAndThatIsSaid() = runTest {
        val viewModel = started()
        val paths = listOf("/home/ana/fotos.zip", "/home/ana/Clase.pdf", "/home/ana/Otra.docx")
        viewModel.onIntent(intent = ChatIntent.OnFilesDrop(paths = paths))
        advanceUntilIdle()
        val state = viewModel.state.value
        assertEquals(expected = "Clase.pdf", actual = state.attached?.name)
        assertEquals(expected = AttachProblem.ONE_AT_A_TIME, actual = state.attachProblem)
    }

    @Test
    fun aDragOverTheChatShowsTheZoneUntilItIsDropped() = runTest {
        val viewModel = started()
        viewModel.onIntent(intent = ChatIntent.OnDropOver(isOver = true))
        val over = viewModel.state.value.isDropping
        viewModel.onIntent(intent = ChatIntent.OnFilesDrop(paths = listOf("/home/ana/Clase.pdf")))
        val shown = listOf(over, viewModel.state.value.isDropping)
        val expected = listOf(true, false)
        assertEquals(expected = expected, actual = shown)
    }

    @Test
    fun whileTheFileIsReadNothingIsSent() = runTest {
        val viewModel = started()
        reader.isSlow = true
        viewModel.onIntent(intent = ChatIntent.OnFilesDrop(paths = listOf("/home/ana/Clase.pdf")))
        viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = "Resume esto"))
        val isBlocked = !viewModel.state.value.canSend
        advanceUntilIdle()
        assertTrue(actual = isBlocked)
        assertTrue(actual = viewModel.state.value.canSend)
    }

    @Test
    fun aNewDropTakesThePlaceOfOneStillRead() = runTest {
        val viewModel = started()
        reader.isSlow = true
        viewModel.onIntent(intent = ChatIntent.OnFilesDrop(paths = listOf("/home/ana/Lento.pdf")))
        viewModel.onIntent(intent = ChatIntent.OnFilesDrop(paths = listOf("/home/ana/Clase.pdf")))
        advanceUntilIdle()
        assertEquals(expected = "Clase.pdf", actual = viewModel.state.value.attached?.name)
    }

    @Test
    fun anActionTheChatCannotSendLeavesWhatIsTyped() = runTest {
        val viewModel = dropped(path = "/home/ana/Clase.pdf")
        viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = false))
        viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = "Mi pregunta"))
        viewModel.onIntent(intent = ChatIntent.OnAttachedAsk(request = "Resume este archivo"))
        advanceUntilIdle()
        assertEquals(expected = "Mi pregunta", actual = viewModel.state.value.question)
        assertTrue(actual = viewModel.state.value.entries.isEmpty())
    }

    @Test
    fun aReaderThatBreaksLeavesTheFileUnreadAndTheChatFree() = runTest {
        val viewModel = dropped(path = "/home/ana/Roto.ppt")
        val state = viewModel.state.value
        assertEquals(expected = AttachProblem.UNREADABLE, actual = state.attachProblem)
        assertTrue(actual = !state.isReading)
    }

    @Test
    fun aReadIsStoppedByItsCross() = runTest {
        val viewModel = started()
        reader.isSlow = true
        viewModel.onIntent(intent = ChatIntent.OnFilesDrop(paths = listOf("/home/ana/Clase.pdf")))
        viewModel.onIntent(intent = ChatIntent.OnAttachedRemove)
        advanceUntilIdle()
        assertNull(actual = viewModel.state.value.attached)
        assertTrue(actual = !viewModel.state.value.isReading)
    }

    private fun tasksOf(viewModel: ChatViewModel): List<String> =
        viewModel.state.value.entries.map { it.task }

    private fun TestScope.dropped(path: String): ChatViewModel {
        val viewModel = started()
        viewModel.onIntent(intent = ChatIntent.OnFilesDrop(paths = listOf(path)))
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.asked(viewModel: ChatViewModel, question: String) {
        viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = question))
        viewModel.onIntent(intent = ChatIntent.OnSend)
        advanceUntilIdle()
    }

    private fun TestScope.started(): ChatViewModel {
        val viewModel = chatViewModel(
            engine = FakeLlmEngine(),
            store = FakeNoteContentStore(),
            index = FakeVectorIndex(),
            embedder = FakeTextEmbedder(),
            runner = FakeActionRunner(),
            history = FakeChatHistoryStore(),
            clipboard = FakeTextClipboard(),
            documentReader = reader
        )

        viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
        advanceUntilIdle()
        return viewModel
    }

    // Reads every file as TEXT but a scan, and keeps where and how each was read; [isSlow], a second to read.
    private class RecordingReader : DocumentReader {
        val reads = mutableListOf<String>()
        var isSlow = false

        override suspend fun read(
            vaultPath: String,
            path: RelativePath,
            format: DocumentFormat?
        ): Outcome<DocumentText, DocumentError> {
            reads += "$vaultPath|${path.value}|$format"
            if (isSlow) delay(timeMillis = 1_000)
            if (path.name == "Roto.ppt") throw NotImplementedError(BROKEN)

            return if (path.name == "Escaneo.pdf") {
                Outcome.Failure(error = DocumentError.NoText)
            } else {
                Outcome.Success(value = DocumentText(text = TEXT))
            }
        }
    }

    private companion object {
        const val BROKEN = "no parser for this file"
        const val TEXT = "La fotosíntesis convierte luz en energía."
    }
}
