package app.notekea.chat.domain.writing

import app.notekea.charts.data.GhostChartCodec
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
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
    private val store = FakeNoteContentStore()
    private val files = FakeNoteFileOperations()

    private val composer = ComposeNotesUseCase(
        llmEngine = FakeLlmEngine(),
        noteTextCache = NoteTextCache(contentStore = store),
        notesReader = GhostTextNotesReader(),
        chartMaker = ChartsForChat(codec = codec, contentStore = store, files = files)
    )

    private suspend fun drafted(
        text: String,
        drawn: Set<RelativePath> = emptySet()
    ): Outcome<ActionStep, ActionProblem> = composer(
        step = ActionStep(
            kind = ActionKind.CREATE_CHART,
            folder = RelativePath(value = "Tienda"),
            title = "Pedidos",
            text = text
        ),
        request = "haz un diagrama de los pedidos",
        vaultPath = VAULT,
        notes = emptyList(),
        drawn = drawn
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

    // "Improve the chart" made "FODA 1" beside the first (dogfood 2026-12-07): the chart of that name and place is the
    // one changed, written over only as it is now; a new chart changes none.
    @Test
    fun `a chart drawn under the name and folder of one there changes that one, as it is now`() =
        runTest {
            val first = (drafted(text = "Pedido -> Enviar") as Outcome.Success).value
            val path = RelativePath(value = "Tienda/Pedidos.canvas")
            store.texts[path] = BEFORE

            val again = (
                drafted(text = "Pedido -> Cobrar -> Enviar", drawn = setOf(path)) as Outcome.Success
                ).value

            assertEquals(
                expected = listOf(emptyList<RelativePath>(), null, listOf(path), BEFORE, path),
                actual = listOf(
                    first.notes,
                    first.line,
                    again.notes,
                    again.line,
                    again.content.single().path
                )
            )
        }

    // A chart of that name the chat did not draw is the person's own: drawn over, it would be a change nobody asked for
    // (review of #196). The new chart takes the next free name and changes none.
    @Test
    fun `a chart named as one the chat did not draw takes the next free name`() = runTest {
        val path = RelativePath(value = "Tienda/Pedidos.canvas")
        store.texts[path] = BEFORE
        files.existing += path
        val step = (drafted(text = "Pedido -> Enviar") as Outcome.Success).value

        assertEquals(
            expected = listOf("Tienda/Pedidos 1.canvas", "[]", "null"),
            actual = listOf(
                step.content.single().path.value,
                step.notes.toString(),
                step.line.toString()
            )
        )
    }

    // A file of the chart's name that cannot be read is no chart to change: the new one takes the next free name.
    @Test
    fun `a chart named as a file that cannot be read takes the next free name`() = runTest {
        val path = RelativePath(value = "Tienda/Pedidos.canvas")
        store.unreadable += path
        files.existing += path
        val step = (drafted(text = "Pedido -> Enviar") as Outcome.Success).value

        assertEquals(
            expected = listOf("Tienda/Pedidos 1.canvas", "[]"),
            actual = listOf(step.content.single().path.value, step.notes.toString())
        )
    }

    private companion object {
        const val BEFORE = "{\"nodes\":[]}"
    }
}
