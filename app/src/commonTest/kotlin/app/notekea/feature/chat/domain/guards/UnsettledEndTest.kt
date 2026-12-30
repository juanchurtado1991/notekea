package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.frame.CandidateLines
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.frame.FrameQuestions
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.NoteEntries
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.frame.Wording
import app.notekea.feature.chat.domain.frame.candidate
import app.notekea.feature.chat.domain.frame.entriesOf
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.FoundOrigin
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.understand.Asked
import app.notekea.feature.chat.domain.understand.AskedChange
import app.notekea.feature.chat.domain.understand.WorkKind
import app.notekea.feature.chat.domain.writing.NoteDraft
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class UnsettledEndTest {
    private suspend fun askedAt(
        state: TurnState,
        rewrites: List<ActionStep> = emptyList(),
        texts: Map<RelativePath, String> = emptyMap()
    ): List<String> {
        val engine = FakeLlmEngine()

        val marks = ChangeMarks(
            MarkQuestion(engine, GhostModelJson()),
            DailyNoteCheck(null),
            OneOrMore(engine, GhostModelJson()),
            FrameQuestions(engine, GhostModelJson())
        ) { _, _ -> texts }

        return marks
            .of(state, rewrites)
            ?.choices
            .orEmpty()
            .keys
            .toList()
    }

    private fun stateOf(step: PlannedStep, asked: AskedChange = AskedChange.EDIT_TEXT): TurnState {
        val state = RulesOfApp.stateOf(
            TASK,
            listOf(ProposeTool()),
            listOf(entry(ARE_PAS.value)),
            frame = TaskFrame(
                listOf(FrameTarget(ARE_PAS, INGREDIENTS)),
                FrameCount.ONE,
                listOf(ARE_PAS),
                isOfLine = true
            ),
            kind = WorkKind.WRITE,
            reading = Asked("", setOf(asked)),
            today = "2026-12-13"
        )

        state.turn.work.change(step)
        return state
    }

    @Test
    fun `an entry left open holds back no cards of the note nor a chart, and holds back a changed line`() = runTest {
        val cards = PlannedStep(ActionKind.MAKE_CARDS, notes = listOf(NOTE))

        val line = PlannedStep(
            ActionKind.CHANGE_LINE,
            mapOf(ActionField.TEXT to "3 cups of warm water", ActionField.LINE to "2½ cups of warm water"),
            listOf(NOTE)
        )

        val chart = PlannedStep(ActionKind.CREATE_CHART)

        val held = listOf(cards, line, chart).map { step ->
            askedAt(stateOf(step)).isNotEmpty()
        }

        assertEquals(listOf(false, true, false), held)
    }

    @Test
    fun `what is asked to add and a line that is no entry ask nothing, and any other end does`() = runTest {
        val row = PlannedStep(ActionKind.APPEND_TEXT, mapOf(ActionField.TEXT to "1 cup of milk"), listOf(NOTE))
        val heading = mapOf(ActionField.LINE to "## Water", ActionField.TEXT to "## Agua")
        val renamed = PlannedStep(ActionKind.CHANGE_LINE, heading, listOf(NOTE))
        val taken = PlannedStep(ActionKind.REMOVE_LINE, mapOf(ActionField.LINE to "1 teaspoon of salt"), listOf(NOTE))
        val none = stateOf(row).also { state -> state.turn.work.remove { true } }
        none.found += readOf(NOTE)

        val ends = listOf(stateOf(row, AskedChange.ADD_TEXT), stateOf(row), stateOf(renamed), stateOf(taken), none)

        assertEquals(listOf(false, true, false, true, true), ends.map { askedAt(it).isNotEmpty() })
    }

    private fun readOf(note: String) = Found(ToolResult("read", notes = listOf(note)), FoundOrigin.RESULT)

    @Test
    fun `with nothing changed, lines are asked about unless none writes the thing and others were read`() = runTest {
        val note = candidate("Hus/Guide.md", listOf("- [ ] Vask gulvet", "- [ ] Vand planterne"))

        suspend fun askedOf(request: String, thing: String, read: String? = null): List<String> {
            val asked = CandidateLines.of(Wording(thing, request), note, listOf(note), null)
            val target = FrameTarget(note.path, note.entries, lines = asked)
            val frame = TaskFrame(listOf(target), FrameCount.ONE, listOf(note.path), thing, isOfLine = true)
            val notes = listOf(entry(note.path.value), entry("Hus/Rejse.md"))
            val state = RulesOfApp.stateOf(request, listOf(ProposeTool()), notes, frame)
            read?.let { state.found += readOf(it) }
            return askedAt(state)
        }

        val lines = note.entries.map { it.line }
        val moved = "udskyd bestil billetterne to uger"

        assertEquals(
            listOf(lines, emptyList(), lines, lines),
            listOf(
                askedOf(moved, "bestil billetterne"),
                askedOf(moved, "bestil billetterne", read = "Hus/Rejse"),
                askedOf(moved, "bestil billetterne", read = "Hus/Guide"),
                askedOf("udskyd det med gulvet", "det med gulvet", read = "Hus/Rejse")
            )
        )
    }

    private suspend fun askedOf(
        request: String,
        lines: List<FrameEntry>,
        vararg changed: String,
        isOfLine: Boolean = true
    ): List<String> {
        val note = candidate("Casa/Pagos.md").copy(entries = lines, body = lines.map { it.line })
        val asked = CandidateLines.of(Wording("el pago", request), note, listOf(note), null)
        val target = FrameTarget(note.path, lines, lines = asked)
        val frame = TaskFrame(listOf(target), FrameCount.ONE, listOf(note.path), isOfLine = isOfLine)
        val state = RulesOfApp.stateOf(request, listOf(ProposeTool()), frame = frame, kind = WorkKind.ORGANIZE)

        changed.forEach { line ->
            state.turn.work.change(PlannedStep(ActionKind.CHANGE_LINE, mapOf(ActionField.LINE to line)))
        }

        return askedAt(state)
    }

    @Test
    fun `a line changed is asked about with those the request does not tell it from, open or not`() = runTest {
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

    @Test
    fun `a line changed for a request that is of no line is not asked about, in any language`() = runTest {
        val rows = entriesOf("- Lena 40", "- Marta 40")

        val asked = listOf("ordena los pagos", "put the payments in dollars").map { request ->
            listOf(true, false).map { askedOf(request, rows, "- Lena 40", isOfLine = it) }
        }

        assertEquals(List(2) { listOf(rows.map { it.line }, emptyList()) }, asked)
    }

    @Test
    fun `each change is told or asked about, whatever the others beside it are`() = runTest {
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

    private suspend fun askedOver(
        request: String,
        thing: String,
        rows: List<String>,
        old: String,
        new: String
    ): List<String> {
        val note = candidate("Plan/Week.md", rows)
        val asked = CandidateLines.of(Wording(thing, request), note, listOf(note), null)
        val target = FrameTarget(note.path, note.entries, lines = asked)
        val frame = TaskFrame(listOf(target), FrameCount.ONE, listOf(note.path), isOfLine = true)
        val state = RulesOfApp.stateOf(request, listOf(ProposeTool()), frame = frame, kind = WorkKind.ORGANIZE)
        val change = mapOf(ActionField.LINE to old, ActionField.TEXT to new)
        state.turn.work.change(PlannedStep(ActionKind.CHANGE_LINE, change))
        return askedAt(state)
    }

    @Test
    fun `an entry written again in a line that is none is a change of it, in any language`() = runTest {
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

    @Test
    fun `a new value that another line writes too copies none, in any language`() = runTest {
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

    private suspend fun askedToTick(text: String, thing: String, lines: List<String>, isMeant: Boolean): List<String> {
        val list = candidate("Home/List.md", lines)
        val other = RelativePath("Home/Other.md")
        val asked = CandidateLines.of(Wording(thing, "tick $thing off"), list, listOf(list), null)
        val target = if (isMeant) FrameTarget(list.path, list.entries, lines = asked) else FrameTarget(other)
        val frame = TaskFrame(listOf(target), FrameCount.ONE, listOf(target.note), thing, isOfLine = true)
        val notes = listOf(entry(list.path.value), entry(other.value))
        val state = RulesOfApp.stateOf("tick $thing off", listOf(ProposeTool()), notes, frame, kind = WorkKind.ORGANIZE)

        val ticked = mapOf(ActionField.NOTE to "Home/List", ActionField.TEXT to text)
        val step = PlannedStep(ActionKind.COMPLETE_TASK, ticked)
        state.turn.work.change(step)

        val texts = mapOf(list.path to lines.joinToString("\n"))
        return askedAt(state, texts = texts)
    }

    @Test
    fun `a task marked done is looked at among those still to do, in any language and any note`() = runTest {
        val milk = listOf("- [x] Milk", "- [ ] Milk")
        val pane = listOf("- [x] Pane", "- [ ] Pane", "- [ ] Pane integrale")

        assertEquals(
            List(2) { listOf(emptyList(), pane.drop(1)) },
            listOf(true, false).map { isMeant ->
                listOf(askedToTick("Milk", "milk", milk, isMeant), askedToTick("Pane", "il pane", pane, isMeant))
            }
        )
    }

    @Test
    fun `a note written again that swaps two words of a line changes it, in any language, a table not`() = runTest {
        val shifts = listOf("- Luis covers Marta", "- Rosa covers Ana")
        val dienste = listOf("- Luis vertritt Marta", "- Rosa vertritt Uwe")
        val english = shifts.joinToString("\n")
        val german = dienste.joinToString("\n")
        val swapped = german.replace(dienste[0], "- Marta vertritt Luis")
        val table = "| Who |\n|---|\n| Luis covers Marta |\n| Rosa covers Ana |"

        assertEquals(
            listOf(shifts, dienste, emptyList()),
            listOf(
                askedAgain(english, "swap the shift", "the shift", english.replace(shifts[0], "- Marta covers Luis")),
                askedAgain(german, "tausch den Dienst", "den Dienst", swapped),
                askedAgain(english, "make the shift a table", "the shift", table)
            )
        )
    }

    private suspend fun askedAgain(body: String, request: String, thing: String, vararg texts: String): List<String> {
        val lists = RelativePath("Haus/Umzug.md")
        val note = candidate(lists.value).copy(entries = NoteEntries.of(body), body = body.lines())
        val asked = CandidateLines.of(Wording(thing, request), note, listOf(note), null)
        val target = FrameTarget(lists, note.entries, lines = asked)
        val frame = TaskFrame(listOf(target), FrameCount.ONE, listOf(lists), thing, isOfLine = true)
        val state = RulesOfApp.stateOf(request, listOf(ProposeTool()), listOf(entry(lists.value)), frame)
        val fields = mapOf(ActionField.NOTE to "Haus/Umzug", ActionField.TEXT to request)
        state.turn.work.change(PlannedStep(ActionKind.REWRITE_NOTE, fields))

        val written = texts.map { text ->
            val content = listOf(NoteDraft(lists, text))
            ActionStep(ActionKind.REWRITE_NOTE, listOf(lists), line = body, content = content)
        }

        return askedAt(state, written)
    }

    @Test
    fun `a note written again asks about an entry it adds to, or of whose copies it leaves out one`() = runTest {
        val shops = "# Aldi\n- Leite de amêndoa\n- Leite\n\n# Lidl\n- Leite\n- Pão"
        val withoutLidl = "# Aldi\n- Leite de amêndoa\n- Leite\n\n# Lidl\n- Pão"
        val withoutBoth = "# Aldi\n- Leite de amêndoa\n\n# Lidl\n- Pão"
        val turned = "# Lidl\n- Pão\n- Leite\n\n# Aldi\n- Leite\n- Leite de amêndoa"
        val milks = listOf("- Leite de amêndoa", "- Leite (Aldi)", "- Leite (Lidl)")
        val visits = "# Consultas\n- 9:00 Dentista\n- 11:00 Dentista\n- 13:00 Dentista"

        assertEquals(
            listOf(milks, milks, emptyList(), emptyList(), visits.lines().drop(1)),
            listOf(
                askedAgain(shops, "tira o leite", "o leite", withoutLidl),
                askedAgain(shops, "tira o leite", "o leite", withoutBoth),
                askedAgain(shops, "tira o leite do Lidl", "o leite do Lidl", withoutLidl),
                askedAgain(shops, "arruma a lista do leite", "a lista do leite", turned),
                askedAgain(
                    visits,
                    "marca a consulta como confirmada",
                    "a consulta",
                    visits.replace("11:00 Dentista", "11:00 Dentista (confirmada)")
                )
            )
        )
    }

    @Test
    fun `a note written again asks about an entry it says otherwise, never of headings, order or marks`() = runTest {
        val body = "# Ziele\n- [ ] Kisten packen\n- [ ] Strom ummelden"
        val lines = listOf("- [ ] Kisten packen", "- [ ] Strom ummelden")

        val renamed = "nenne den Abschnitt Ziele in Zwecke um"
        val table = "# Ziele\n| Aufgabe |\n|---|\n| Strom ummelden |\n| Kisten packen |"
        val reworded = "# Ziele\n- [ ] Kartons packen\n- [ ] Strom ummelden"

        assertEquals(
            listOf(emptyList(), emptyList(), emptyList(), lines, emptyList()),
            listOf(
                askedAgain(body, renamed, "den Abschnitt Ziele"),
                askedAgain(body, renamed, "den Abschnitt Ziele", body.replace("Ziele", "Zwecke")),
                askedAgain(body, "mach eine Tabelle daraus", "die Liste", table),
                askedAgain(body, "sag die Aufgabe anders", "die Aufgabe", reworded),
                askedAgain(body, "sag das mit den Kisten anders", "das mit den Kisten", reworded)
            )
        )
    }

    @Test
    fun `the entries left open in a note are asked about only when the change is in that note`() = runTest {
        val tarefas = RelativePath("Casa/Tarefas.md")
        val lines = entriesOf("- [ ] Pintar a porta", "- [ ] Regar o jardim")
        val frame = TaskFrame(listOf(FrameTarget(tarefas, lines)), FrameCount.ONE, listOf(tarefas), isOfLine = true)
        val notes = listOf(entry(tarefas.value), entry("Casa/Viagem.md"))

        val asked = listOf("Casa/Viagem", "Casa/Tarefas").map { note ->
            val state = RulesOfApp.stateOf("adia a reserva do voo", listOf(ProposeTool()), notes, frame)
            val task = mapOf(ActionField.NOTE to note, ActionField.TEXT to "Reservar o voo")
            state.turn.work.change(PlannedStep(ActionKind.ADD_TASK, task))
            askedAt(state)
        }

        assertEquals(listOf(emptyList(), lines.map { it.line }), asked)
    }

    private companion object {
        const val TASK = "hazme tarjetas de estudio de la receta de arepas"
        const val NOTE = "Recipes/Arepas"
        val ARE_PAS = RelativePath("Recipes/Arepas.md")
        val INGREDIENTS = entriesOf("2 cups of pre-cooked corn flour", "2½ cups of warm water", "1 teaspoon of salt")
    }
}
