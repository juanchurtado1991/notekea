package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.documents.domain.DocumentText
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.domain.context.AttachedFile
import app.notekea.feature.chat.domain.context.ContextBudget
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.presentation.ask
import app.notekea.feature.chat.presentation.chatViewModel
import app.notekea.feature.chat.presentation.model.AttachProblem
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.ready
import app.notekea.feature.chat.presentation.send
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ChatAttachingTest : ViewModelTestBase() {
    private val reader = RecordingReader()

    @Test
    fun aDroppedDocumentIsReadFromItsFolderAndShown() = runTest {
        val viewModel = dropped("/home/ana/Clase.pdf")
        val shown = AttachedFile("Clase.pdf", TEXT, 6, false)
        assertEquals(listOf("/home/ana/|Clase.pdf|PDF"), reader.reads)
        assertEquals(shown, viewModel.state.value.attached)
    }

    @Test
    fun theNextRequestCarriesTheTextOnceAndLetsItGo() = runTest {
        val viewModel = dropped("/home/ana/Clase.pdf")
        ask(viewModel, "Crea una nota con esto")
        ask(viewModel, "Gracias")
        val tasks = listOf("Crea una nota con esto\n\n$TEXT", "Gracias")
        assertEquals(tasks, tasksOf(viewModel))
        assertNull(viewModel.state.value.attached)
    }

    @Test
    fun whatWasPastedIsNotTakenAsTypedAndOnlyInItsOwnMessage() = runTest {
        val viewModel = ready(chatViewModel(FakeLlmEngine()), emptyList())
        viewModel.onIntent(ChatIntent.OnPaste("Una lista"))
        ask(viewModel, "Hola\n\nUna lista\n\nguárdala")
        ask(viewModel, "Hola\n\nUna lista")

        val words = viewModel.state.value.entries
            .map { it.task.newest.words }
        assertEquals(listOf("Hola\n\nguárdala", "Hola\n\nUna lista"), words)
    }

    @Test
    fun anActionOfTheCardAsksWithTheText() = runTest {
        val viewModel = dropped("/home/ana/Clase.pdf")
        viewModel.onIntent(ChatIntent.OnAttachedAsk("Resume este archivo"))
        advanceUntilIdle()
        val asked = "Resume este archivo\n\n$TEXT"
        assertEquals(listOf(asked), tasksOf(viewModel))
    }

    @Test
    fun aDroppedNoteIsReadAsPlainText() = runTest {
        val viewModel = dropped("C:\\Notas\\Ideas.md")
        assertEquals(listOf("C:/Notas/|Ideas.md|TEXT"), reader.reads)
        assertEquals(
            "Ideas.md",
            viewModel.state.value.attached
                ?.name
        )
    }

    @Test
    fun aKindNotekeaCannotReadAttachesNothing() = runTest {
        val viewModel = dropped("/home/ana/fotos.zip")
        val problem = viewModel.state.value.attachProblem
        assertTrue(reader.reads.isEmpty())
        assertEquals(AttachProblem.UNSUPPORTED, problem)
        assertNull(viewModel.state.value.attached)
    }

    @Test
    fun aFileThatFailsSaysSo() = runTest {
        val viewModel = dropped("/home/ana/Escaneo.pdf")
        val problem = viewModel.state.value.attachProblem
        assertEquals(AttachProblem.UNREADABLE, problem)
        assertNull(viewModel.state.value.attached)
    }

    @Test
    fun aLongFileIsKeptWholeForItsNoteAndCutInThePromptWhenItsTurnStarts() = runTest {
        val counted = mutableListOf<String>()
        val prompts = mutableListOf<String>()
        val engine = FakeLlmEngine()

        engine.tokensOf = {
            counted += it
            it.length / 4
        }

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of("write")
                }

                asked.startsWith(LOOP_PROMPT) -> {
                    prompts += messages.last().text
                    if (prompts.size == 1) CREATE else PROPOSE
                }

                else -> {
                    ""
                }
            }
        }

        val viewModel = ready(chatViewModel(engine, documentReader = reader), emptyList())
        send(viewModel, ChatIntent.OnFilesDrop(listOf("/home/ana/Libro.pdf")))
        val attached = viewModel.state.value.attached
        val isUncounted = counted.isEmpty()
        send(viewModel, ChatIntent.OnAttachedAsk("Create a note from the attached file"))

        val note = viewModel.state.value.entries
            .single()
            .action
            ?.steps
            ?.single()
            ?.content
            ?.single()
            ?.text
            .orEmpty()

        assertEquals(
            listOf(true, false, true, true, false),
            listOf(
                isUncounted,
                attached?.isCut,
                LONG in note,
                ContextBudget.CUT in prompts.first(),
                LONG in prompts.first()
            )
        )
    }

    @Test
    fun removedTheRequestGoesAlone() = runTest {
        val viewModel = dropped("/home/ana/Clase.pdf")
        viewModel.onIntent(ChatIntent.OnAttachedRemove)
        viewModel.onIntent(ChatIntent.OnAttachedAsk("Resume este archivo"))
        ask(viewModel, "Hola")
        assertEquals(listOf("Hola"), tasksOf(viewModel))
    }

    @Test
    fun aFileAtADrivesRootIsReadFromTheRoot() = runTest {
        dropped("C:\\Clase.pdf")
        assertEquals(listOf("C:/|Clase.pdf|PDF"), reader.reads)
    }

    @Test
    fun ofSeveralFilesTheFirstReadableIsTakenAndThatIsSaid() = runTest {
        val viewModel = started()
        val paths = listOf("/home/ana/fotos.zip", "/home/ana/Clase.pdf", "/home/ana/Otra.docx")
        viewModel.onIntent(ChatIntent.OnFilesDrop(paths))
        advanceUntilIdle()
        val state = viewModel.state.value
        assertEquals("Clase.pdf", state.attached?.name)
        assertEquals(AttachProblem.ONE_AT_A_TIME, state.attachProblem)
    }

    @Test
    fun aDragOverTheChatShowsTheZoneUntilItIsDropped() = runTest {
        val viewModel = started()
        viewModel.onIntent(ChatIntent.OnDropOver(true))
        val over = viewModel.state.value.isDropping
        viewModel.onIntent(ChatIntent.OnFilesDrop(listOf("/home/ana/Clase.pdf")))
        val shown = listOf(over, viewModel.state.value.isDropping)
        val expected = listOf(true, false)
        assertEquals(expected, shown)
    }

    @Test
    fun whileTheFileIsReadNothingIsSent() = runTest {
        val viewModel = started()
        reader.isSlow = true
        viewModel.onIntent(ChatIntent.OnFilesDrop(listOf("/home/ana/Clase.pdf")))
        viewModel.onIntent(ChatIntent.OnQuestionChange("Resume esto"))
        val isBlocked = !viewModel.state.value.canSend
        advanceUntilIdle()
        assertTrue(isBlocked)
        assertTrue(viewModel.state.value.canSend)
    }

    @Test
    fun aNewDropTakesThePlaceOfOneStillRead() = runTest {
        val viewModel = started()
        reader.isSlow = true
        viewModel.onIntent(ChatIntent.OnFilesDrop(listOf("/home/ana/Lento.pdf")))
        viewModel.onIntent(ChatIntent.OnFilesDrop(listOf("/home/ana/Clase.pdf")))
        advanceUntilIdle()
        assertEquals(
            "Clase.pdf",
            viewModel.state.value.attached
                ?.name
        )
    }

    @Test
    fun anActionTheChatCannotSendLeavesWhatIsTyped() = runTest {
        val viewModel = dropped("/home/ana/Clase.pdf")
        viewModel.onIntent(ChatIntent.OnIndexChange(false))
        viewModel.onIntent(ChatIntent.OnQuestionChange("Mi pregunta"))
        viewModel.onIntent(ChatIntent.OnAttachedAsk("Resume este archivo"))
        advanceUntilIdle()
        assertEquals("Mi pregunta", viewModel.state.value.question)
        assertTrue(
            viewModel.state.value.entries
                .isEmpty()
        )
    }

    @Test
    fun aReaderThatBreaksLeavesTheFileUnreadAndTheChatFree() = runTest {
        val viewModel = dropped("/home/ana/Roto.ppt")
        val state = viewModel.state.value
        assertEquals(AttachProblem.UNREADABLE, state.attachProblem)
        assertTrue(!state.isReading)
    }

    @Test
    fun aReadIsStoppedByItsCross() = runTest {
        val viewModel = started()
        reader.isSlow = true
        viewModel.onIntent(ChatIntent.OnFilesDrop(listOf("/home/ana/Clase.pdf")))
        viewModel.onIntent(ChatIntent.OnAttachedRemove)
        advanceUntilIdle()
        assertNull(viewModel.state.value.attached)
        assertTrue(!viewModel.state.value.isReading)
    }

    @Test
    fun aFileThatCannotBeTakenLeavesTheOneAttached() = runTest {
        val viewModel = dropped("/home/ana/Clase.pdf")

        val kept = listOf("/home/ana/fotos.zip", "/home/ana/Escaneo.pdf").map { path ->
            viewModel.onIntent(ChatIntent.OnFilesDrop(listOf(path)))
            advanceUntilIdle()
            viewModel.state.value.let { it.attached?.name to it.attachProblem }
        }

        val expected = listOf("Clase.pdf" to AttachProblem.UNSUPPORTED, "Clase.pdf" to AttachProblem.UNREADABLE)
        assertEquals(expected, kept)
    }

    @Test
    fun aNewReadThatIsStoppedLeavesTheFileAttached() = runTest {
        val viewModel = dropped("/home/ana/Clase.pdf")
        reader.isSlow = true
        viewModel.onIntent(ChatIntent.OnFilesDrop(listOf("/home/ana/Otra.docx")))
        viewModel.onIntent(ChatIntent.OnAttachedRemove)
        advanceUntilIdle()
        assertEquals("Clase.pdf" to false, viewModel.state.value.let { it.attached?.name to it.isReading })
    }

    private fun tasksOf(viewModel: ChatViewModel): List<String> = viewModel.state.value.entries
        .map { it.task.text }

    private fun TestScope.dropped(path: String): ChatViewModel {
        val viewModel = started()
        viewModel.onIntent(ChatIntent.OnFilesDrop(listOf(path)))
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.started(): ChatViewModel = ready(chatViewModel(FakeLlmEngine(), documentReader = reader))

    private class RecordingReader : DocumentReader {
        val reads = mutableListOf<String>()
        var isSlow = false

        override suspend fun read(
            vaultPath: String,
            path: RelativePath,
            format: DocumentFormat?
        ): Outcome<DocumentText, DocumentError> {
            reads += "$vaultPath|${path.value}|$format"
            if (isSlow) delay(1_000)
            if (path.name == "Roto.ppt") throw NotImplementedError(BROKEN)

            return if (path.name == "Escaneo.pdf") {
                Outcome.Failure(DocumentError.NoText)
            } else {
                Outcome.Success(DocumentText(if (path.name == "Libro.pdf") LONG else TEXT))
            }
        }
    }

    private companion object {
        const val BROKEN = "no parser for this file"
        val LONG = "palabra ".repeat(1_900).trim()
        const val CREATE = """{"tool":"create_note","title":"Libro"}"""
        const val PROPOSE = """{"tool":"propose","summary":"A note Libro."}"""
        const val TEXT = "La fotosíntesis convierte luz en energía."
    }
}
