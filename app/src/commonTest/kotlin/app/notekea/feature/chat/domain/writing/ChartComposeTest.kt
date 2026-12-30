package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.charts.data.GhostChartCodec
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.shell.data.chat.ChartsForChat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ChartComposeTest {
    private val codec = GhostChartCodec()
    private val store = FakeNoteContentStore()
    private val files = FakeNoteFileOperations()

    private val composer = ComposeNotesUseCase(
        FakeLlmEngine(),
        NoteTextCache(store),
        GhostTextNotesReader(),
        GhostModelJson(),
        chartMaker = ChartsForChat(codec, store, files)
    )

    private suspend fun drafted(
        text: String,
        drawn: Set<RelativePath> = emptySet()
    ): Outcome<ActionStep, ActionProblem> = composer(
        ActionStep(
            ActionKind.CREATE_CHART,
            folder = RelativePath("Tienda"),
            title = "Pedidos",
            text = text
        ),
        TurnTask("haz un diagrama de los pedidos"),
        VAULT,
        emptyList(),
        drawn = drawn
    )

    @Test
    fun `the chart's file is drawn from its steps and arrows, under its title`() = runTest {
        val step = (drafted(text = "Pedido -> ¿Pagó?\n¿Pagó? -> Enviar: sí") as Outcome.Success).value

        val draft = step.content.single()

        val boxes = codec
            .read(draft.text)
            ?.nodes
            ?.map { it.text }

        val shown = listOf(draft.path.value) + boxes.orEmpty()

        assertEquals(listOf("Tienda/Pedidos.canvas", "Pedido", "¿Pagó?", "Enviar"), shown)
    }

    @Test
    fun `a chart with no step is said to miss its text`() = runTest {
        val problem = (drafted(text = " ") as Outcome.Failure).error
        val missing = ActionProblem.Missing(ActionKind.CREATE_CHART, ActionField.TEXT)
        assertEquals(missing, problem)
    }

    @Test
    fun `a chart drawn under the name and folder of one there changes that one, as it is now`() = runTest {
        val first = (drafted(text = "Pedido -> Enviar") as Outcome.Success).value
        val path = RelativePath("Tienda/Pedidos.canvas")
        store.texts[path] = BEFORE

        val again = (
            drafted(text = "Pedido -> Cobrar -> Enviar", drawn = setOf(path)) as Outcome.Success
        ).value

        assertEquals(
            listOf(emptyList<RelativePath>(), null, listOf(path), BEFORE, path),
            listOf(
                first.notes,
                first.line,
                again.notes,
                again.line,
                again.content.single().path
            )
        )
    }

    @Test
    fun `a chart named as one the chat did not draw takes the next free name`() = runTest {
        val path = RelativePath("Tienda/Pedidos.canvas")
        store.texts[path] = BEFORE
        files.existing += path
        val step = (drafted(text = "Pedido -> Enviar") as Outcome.Success).value

        assertEquals(
            listOf("Tienda/Pedidos 1.canvas", "[]", "null"),
            listOf(
                step.content
                    .single()
                    .path.value,
                step.notes.toString(),
                step.line.toString()
            )
        )
    }

    @Test
    fun `a chart named as a file that cannot be read takes the next free name`() = runTest {
        val path = RelativePath("Tienda/Pedidos.canvas")
        store.unreadable += path
        files.existing += path
        val step = (drafted(text = "Pedido -> Enviar") as Outcome.Success).value

        assertEquals(
            listOf("Tienda/Pedidos 1.canvas", "[]"),
            listOf(
                step.content
                    .single()
                    .path.value,
                step.notes.toString()
            )
        )
    }

    private companion object {
        const val BEFORE = "{\"nodes\":[]}"
    }
}
