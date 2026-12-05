package app.notekea.chat.domain.plan

import app.notekea.charts.data.GhostChartCodec
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.shell.data.chat.ChartsForChat
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A chart the chat makes: its steps and arrows drawn by the app into a `.canvas` file named by its title. */
class ChartComposeTest {
    private val codec = GhostChartCodec()
    private val files = FakeNoteFileOperations()

    private val composer = ComposeNotesUseCase(
        llmEngine = FakeLlmEngine(),
        noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()),
        notesReader = GhostTextNotesReader(),
        chartMaker = ChartsForChat(codec = codec, files = files)
    )

    private suspend fun drafted(text: String): Outcome<ActionStep, ActionProblem> = composer(
        step = ActionStep(
            kind = ActionKind.CREATE_CHART,
            folder = RelativePath(value = "Tienda"),
            title = "Pedidos",
            text = text
        ),
        request = "haz un diagrama de los pedidos",
        vaultPath = VAULT,
        notes = emptyList()
    )

    @Test
    fun `the chart's file is drawn from its steps and arrows, under its title`() = runTest {
        val step =
            (drafted(text = "Pedido -> ¿Pagó?\n¿Pagó? -> Enviar: sí") as Outcome.Success).value

        val draft = step.content.single()

        val boxes = codec
            .read(json = draft.text)
            ?.nodes
            ?.map { it.text }

        val shown = listOf(draft.path.value) + boxes.orEmpty()

        assertEquals(
            expected = listOf("Tienda/Pedidos.canvas", "Pedido", "¿Pagó?", "Enviar"),
            actual = shown
        )
    }

    @Test
    fun `a chart with no step is said to miss its text`() = runTest {
        val problem = (drafted(text = " ") as Outcome.Failure).error
        val missing = ActionProblem.Missing(ActionKind.CREATE_CHART, ActionField.TEXT)
        assertEquals(expected = missing, actual = problem)
    }

    // The charts review: a chart named as a file already there was proposed, then failed once confirmed.
    @Test
    fun `a chart named as a file already there takes the next free name`() = runTest {
        files.existing += RelativePath(value = "Tienda/Pedidos.canvas")
        val step = (drafted(text = "Pedido -> Enviar") as Outcome.Success).value

        assertEquals(
            expected = "Tienda/Pedidos 1.canvas",
            actual = step.content.single().path.value
        )
    }
}
