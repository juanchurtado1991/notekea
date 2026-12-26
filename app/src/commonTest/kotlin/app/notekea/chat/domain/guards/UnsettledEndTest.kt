package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.AskedLine
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.frame.candidate
import app.notekea.chat.domain.frame.entriesOf
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** A turn that changes a line the request does not tell from others, or none where one is open, is held back. */
class UnsettledEndTest {
    private fun stateOf(step: PlannedStep, asked: AskedChange = AskedChange.EDIT_TEXT): TurnState {
        val state = RulesOfApp.stateOf(
            TASK,
            listOf(ProposeTool()),
            frame = TaskFrame(
                listOf(FrameTarget(ARE_PAS, INGREDIENTS)),
                FrameCount.ONE,
                listOf(ARE_PAS)
            ),
            kind = WorkKind.WRITE,
            reading = Asked("", setOf(asked)),
            today = "2026-12-13"
        )

        state.turn.work.change(step)
        return state
    }

    @Test
    fun `an entry left open holds back no cards of the note nor a chart, and holds back a changed line`() {
        val cards = PlannedStep(ActionKind.MAKE_CARDS, notes = listOf(NOTE))

        val line = PlannedStep(
            ActionKind.CHANGE_LINE,
            mapOf(ActionField.TEXT to "3 cups of warm water", ActionField.LINE to "2½ cups of warm water"),
            listOf(NOTE)
        )

        // Practice 18 (2026-12-15): a pie of the budget's rows asked which row to update.
        val chart = PlannedStep(ActionKind.CREATE_CHART)

        val held = listOf(cards, line, chart).map { step ->
            UnsettledEnd.of(stateOf(step)) != null
        }

        assertEquals(
            listOf(false, true, false),
            held
        )
    }

    // The measurement of 2026-12-25: a row added, and a heading renamed, asked which of the rows and tasks.
    @Test
    fun `what is asked to add and a line that is no entry ask nothing, and any other end does`() {
        val row = PlannedStep(ActionKind.APPEND_TEXT, mapOf(ActionField.TEXT to "1 cup of milk"), listOf(NOTE))
        val heading = mapOf(ActionField.LINE to "## Water", ActionField.TEXT to "## Agua")
        val renamed = PlannedStep(ActionKind.CHANGE_LINE, heading, listOf(NOTE))
        val taken = PlannedStep(ActionKind.REMOVE_LINE, mapOf(ActionField.LINE to "1 teaspoon of salt"), listOf(NOTE))
        val none = stateOf(row).also { state -> state.turn.work.remove { true } }

        val ends = listOf(stateOf(row, AskedChange.ADD_TEXT), stateOf(row), stateOf(renamed), stateOf(taken), none)

        assertEquals(
            listOf(false, true, false, true, true),
            ends.map { UnsettledEnd.of(it) != null }
        )
    }

    private fun askedOf(request: String, lines: List<FrameEntry>, vararg changed: String): List<String> {
        val note = candidate("Casa/Pagos.md").copy(entries = lines, body = lines.map { it.line })
        val asked = AskedLine.of("el pago", request, note, listOf(note), null)
        val target = FrameTarget(note.path, lines, asked = asked)
        val frame = TaskFrame(listOf(target), FrameCount.ONE, listOf(note.path))
        val state = RulesOfApp.stateOf(request, listOf(ProposeTool()), frame = frame, kind = WorkKind.ORGANIZE)

        changed.forEach { line ->
            state.turn.work.change(PlannedStep(ActionKind.CHANGE_LINE, mapOf(ActionField.LINE to line)))
        }

        return UnsettledEnd.of(state)?.options.orEmpty()
    }

    // The first measurement, 2026-12-26: seven asked with one line named, and three changed one that was not.
    @Test
    fun `a line changed is asked about with those the request does not tell it from, open or not`() {
        val rows = entriesOf("| Lena Ortiz | falta |", "| Marta Ruiz | falta |", "| Lena Vidal | falta |")
        val lines = rows.map { it.line }
        val paid = "marca como hecho el pago de"

        assertEquals(
            listOf(emptyList(), listOf(lines[0], lines[2]), lines, lines + "Vence a las 11:00."),
            listOf(
                askedOf("$paid Lena Ortiz", rows, lines[0]),
                askedOf("$paid Lena", rows, lines[2]),
                askedOf("marca como hecho el pago", rows, lines[1]),
                askedOf("marca como hecho el pago", rows, "Vence a las 11:00.")
            )
        )
    }

    // The review of 2026-12-26: one change told let another go to the card unasked.
    @Test
    fun `each change is told or asked about, whatever the others beside it are`() {
        val rows = entriesOf("| Lena Ortiz | falta |", "| Marta Ruiz | falta |", "| Lena Vidal | falta |")
        val lines = rows.map { it.line }
        val paid = "marca como hecho el pago de"

        assertEquals(
            listOf(emptyList(), listOf(lines[0], lines[2]), lines + "Vence a las 11:00."),
            listOf(
                askedOf("$paid Marta y el de Lena Ortiz", rows, lines[1], lines[0]),
                askedOf("$paid Marta y el de Lena", rows, lines[1], lines[0]),
                askedOf("$paid Marta", rows, lines[1], "Vence a las 11:00.")
            )
        )
    }

    // The lines asked about when [request], of a [thing], turns [old], which is none of [rows], into [new].
    private fun askedOver(request: String, thing: String, rows: List<String>, old: String, new: String): List<String> {
        val note = candidate("Plan/Week.md", rows)
        val asked = AskedLine.of(thing, request, note, listOf(note), null)
        val target = FrameTarget(note.path, note.entries, asked = asked)
        val frame = TaskFrame(listOf(target), FrameCount.ONE, listOf(note.path))
        val state = RulesOfApp.stateOf(request, listOf(ProposeTool()), frame = frame, kind = WorkKind.ORGANIZE)
        val change = mapOf(ActionField.LINE to old, ActionField.TEXT to new)
        state.turn.work.change(PlannedStep(ActionKind.CHANGE_LINE, change))
        return UnsettledEnd.of(state)?.options.orEmpty()
    }

    // The measurement of 2026-12-26: a visit was written again in the heading above it, and nobody was asked which.
    @Test
    fun `an entry written again in a line that is none is a change of it, in any language`() {
        val week = listOf("- Mon 10:00 dentist visit", "- Thu 12:00 dentist visit", "- Fri 9:00 piano")
        val woche = listOf("- 9:00 Besuch bei Greta", "- 11:00 Besuch bei Uwe")
        val uwe = "verschieb den Besuch bei Uwe auf 16:30"
        val renamed = "nenn die Woche von jetzt an Greta"

        assertEquals(
            listOf(week.take(2), woche, emptyList(), emptyList(), emptyList()),
            listOf(
                askedOver(
                    "move my dentist visit to 4:30",
                    "my dentist visit",
                    week,
                    "## Week",
                    "## Week - Mon 16:30 dentist visit"
                ),
                askedOver(
                    "verschieb den Besuch auf 16:30",
                    "den Besuch",
                    woche,
                    "## Woche",
                    "## Woche - 16:30 Besuch bei Uwe"
                ),
                askedOver(uwe, "den Besuch", woche, "## Woche", "## Woche - 16:30 Besuch bei Uwe"),
                askedOver(renamed, "die Woche", woche, "## Woche", "## Greta"),
                askedOver("verschieb den Besuch auf 16:30", "den Besuch", woche, "## Woche", "## Arbeitswoche")
            )
        )
    }

    // The review of 2026-12-27: a new date was taken for the entry of that date, which was asked about.
    @Test
    fun `a new value that another line writes too copies none, in any language`() {
        val plan = listOf("- 2026-12-04 dentist", "- 2026-12-10 gardener")
        val obra = listOf("- segunda: limpeza", "- terça: pintura")

        assertEquals(
            List(2) { emptyList<String>() },
            listOf(
                askedOver(
                    "push the review back two weeks",
                    "the review",
                    plan,
                    "Next review: 2026-11-20",
                    "Next review: 2026-12-04"
                ),
                askedOver(
                    "adia a revisão uns dias",
                    "a revisão",
                    obra,
                    "Próxima revisão: sexta",
                    "Próxima revisão: segunda"
                )
            )
        )
    }

    // The tasks asked about when [text], of a [thing], is marked done in [lines]: of the note the frame means, or not.
    private fun askedToTick(text: String, thing: String, lines: List<String>, isMeant: Boolean): List<String> {
        val list = candidate("Home/List.md", lines)
        val other = RelativePath("Home/Other.md")
        val asked = AskedLine.of(thing, "tick $thing off", list, listOf(list), null)
        val target = if (isMeant) FrameTarget(list.path, list.entries, asked = asked) else FrameTarget(other)
        val frame = TaskFrame(listOf(target), FrameCount.ONE, listOf(target.note), thing, isOfLine = true)
        val notes = listOf(entry(list.path.value), entry(other.value))
        val state = RulesOfApp.stateOf("tick $thing off", listOf(ProposeTool()), notes, frame, kind = WorkKind.ORGANIZE)

        val ticked = mapOf(ActionField.NOTE to "Home/List", ActionField.TEXT to text)
        val step = PlannedStep(ActionKind.COMPLETE_TASK, ticked)
        state.turn.work.change(step)
        return UnsettledEnd.of(state, mapOf(list.path to lines.joinToString("\n")))?.options.orEmpty()
    }

    // The review of 2026-12-27: "Milk" was read as the copy done already, and asked about after every click.
    @Test
    fun `a task marked done is looked at among those still to do, in any language and any note`() {
        val milk = listOf("- [x] Milk", "- [ ] Milk")
        val pane = listOf("- [x] Pane", "- [ ] Pane", "- [ ] Pane integrale")

        assertEquals(
            List(2) { listOf(emptyList(), pane.drop(1)) },
            listOf(true, false).map { isMeant ->
                listOf(askedToTick("Milk", "milk", milk, isMeant), askedToTick("Pane", "il pane", pane, isMeant))
            }
        )
    }

    private companion object {
        const val TASK = "hazme tarjetas de estudio de la receta de arepas"
        const val NOTE = "Recipes/Arepas"
        val ARE_PAS = RelativePath("Recipes/Arepas.md")
        val INGREDIENTS = entriesOf("2 cups of pre-cooked corn flour", "2½ cups of warm water", "1 teaspoon of salt")
    }
}
