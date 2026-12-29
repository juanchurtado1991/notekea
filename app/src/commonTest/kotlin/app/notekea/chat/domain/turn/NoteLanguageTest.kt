package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.frame.candidate
import app.notekea.chat.domain.guards.MarkQuestion
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeLineTool
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A request that writes no word of the line it changes, as it is in another language than the note or says it in
 * another form: a whole turn, where the model marks which lines it may mean and the person is asked unless one is told.
 */
class NoteLanguageTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()

    // The lines the model marks: those that hold one of these.
    private var fits = emptyList<String>()

    // What it writes instead of its marks.
    private var marksReply: String? = null

    // The options asked with when the turn on [request], its thing said by [words], changes [line] of [lines]; none
    // when the card is shown.
    private suspend fun askedOf(
        request: String,
        words: String,
        lines: List<String>,
        line: String
    ): List<String> = askedOf(TurnTask(request), words, lines, line)

    private suspend fun askedOf(
        task: TurnTask,
        words: String,
        lines: List<String>,
        line: String,
        end: String = PROPOSE,
        heading: String? = null
    ): List<String> {
        val note = candidate(PLAN.value, lines, lines.mapNotNull { one -> heading?.let { one to it } }.toMap())
        store.texts[note.path] = (listOfNotNull(heading?.let { "# $it" }) + lines).joinToString("\n")

        val calls = ArrayDeque(
            listOf("""{"tool":"change_line","note":"Home/Plan","line":"$line","text":"$line, ok"}""")
        )

        engine.reply = { messages ->
            val prompt = messages.first().text

            when {
                prompt.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: end
                prompt == MarkQuestion.Things.LINES.instructions -> marksReply ?: marksOf(messages.last().text)
                prompt == FramePrompts.COUNT -> """{"count":"one","words":"$words","thing":"item"}"""
                prompt == FramePrompts.PICK -> """{"pick":"N1"}"""
                else -> RouteReply.of("organize")
            }
        }

        val cache = NoteTextCache(store)
        val framer = TaskFramer(engine, GhostModelJson())

        val last = loopTurn(
            engine,
            cache,
            Toolsets(mapOf(WorkKind.ORGANIZE to listOf(ChangeLineTool(cache), AskUserTool(), ProposeTool()))),
            FrameSource { asked, _, _, _, _, _, _, _ -> framer.frameOf(asked, listOf(note), emptyList(), true) }
        )(
            task,
            VAULT,
            listOf(entry(note.path.value)),
            ActionContext("2026-11-17", notes = listOf("Home/Plan")),
            null
        ).toList().last()

        assertEquals(true, last is AgentStep.Asked || last is AgentStep.Proposed)
        return (last as? AgentStep.Asked)?.options.orEmpty()
    }

    private fun marksOf(question: String): String = question
        .substringBefore("\n\nRequest: ")
        .lines()
        .drop(1)
        .joinToString(",", "{", "}") { line ->
            val mark = if (fits.any { it in line }) "yes" else "no"
            "\"${line.substringBefore(':')}\":\"$mark\""
        }

    // What the model was asked to mark.
    private fun marked(): List<String> = engine.generated
        .filter { it.first().text == MarkQuestion.Things.LINES.instructions }
        .map { it.last().text }

    @Test
    fun `a line of a note in another language is changed when it alone is marked, and nothing is asked`() = runTest {
        val tasks = listOf("- [ ] Renew the passport", "- [ ] Water the plants")
        val steps = listOf("- Mezclar la harina", "- Hornear la masa cuarenta minutos", "- Dejar enfriar")
        val visits = listOf("- Visit of the plumber", "- Visit to Ana")
        fits = listOf("Thursday", "passport", "Hornear", "plumber")

        val asked = listOf(
            askedOf(SOUP, "de soep", MENU, MENU[1]),
            askedOf("borra lo de renovar el pasaporte", "renovar el pasaporte", tasks, tasks[0]),
            askedOf("cut the baking to twenty minutes", "the baking", steps, steps[1]),
            askedOf("anula la visita del fontanero", "la visita del fontanero", visits, visits[0]),
            askedOf("annule la visite du plombier", "la visite du plombier", visits, visits[0])
        )

        assertEquals(List(5) { emptyList<String>() } to 5, asked to marked().size)
    }

    @Test
    fun `the lines are shown as they are written, with the request as it was said`() = runTest {
        fits = listOf("Thursday")
        askedOf(SOUP, "de soep", MENU, MENU[1])

        val shown = "The lines:\n1: ${MENU[0]}\n2: ${MENU[1]}\n3: ${MENU[2]}\n\nRequest: $SOUP"
        assertEquals(listOf(shown), marked())
    }

    @Test
    fun `a thing no line writes in any language is asked about`() = runTest {
        val visits = listOf("- 10:00 Carla", "- 12:00 Berta")
        assertEquals(visits, askedOf("mueve la cita a las 4", "la cita", visits, visits[0]))
    }

    @Test
    fun `a line with the thing in another form is it when it alone is marked`() = runTest {
        val shop = listOf("- Tomate 2 kg", "- Pan 1")
        val calls = listOf("- Anruf Paula", "- Termin Uwe")
        fits = listOf("Tomate", "Paula")

        val asked = listOf(
            askedOf("cambia los tomates a 3 kg", "los tomates", shop, shop[0]),
            askedOf("streich Paulas Anruf", "Paulas Anruf", calls, calls[0])
        )

        assertEquals(List(2) { emptyList() }, asked)
    }

    // Luisa's line is not Luis's: the words alone never settle it.
    @Test
    fun `a line with another name alike the one said is asked about when none is marked, in any language`() = runTest {
        val visits = listOf("- Luisa 10:00", "- Marta 12:00")
        val calls = listOf("- anruf paula", "- einkauf")

        assertEquals(
            listOf(visits, calls),
            listOf(
                askedOf("move luis to 11:00", "luis", visits, visits[0]),
                askedOf("streich den anruf von paul", "den anruf von paul", calls, calls[0])
            )
        )
    }

    @Test
    fun `a line changed that is not the one marked is asked about with it`() = runTest {
        val orders = listOf("- Order 12: Marta", "- Orders for June", "- Lunch with Leo")
        val bills = listOf("- Rechnung Strom", "- Rechnungen 2026", "- Miete")
        fits = listOf("Order 12", "Rechnung Strom")

        val asked = listOf(0, 1).map { line ->
            listOf(
                askedOf("anula el pedido", "el pedido", orders, orders[line]),
                askedOf("cancel the bill", "the bill", bills, bills[line])
            )
        }

        assertEquals(listOf(List(2) { emptyList() }, listOf(orders.take(2), bills.take(2))), asked)
    }

    @Test
    fun `marks that are empty, unread or not all there leave the question`() = runTest {
        val asked = listOf("", "the soup", "{}", """{"2":"yes"}""").map { reply ->
            marksReply = reply
            askedOf(SOUP, "de soep", MENU, MENU[1])
        }

        assertEquals(List(4) { MENU }, asked)
    }

    @Test
    fun `a word that every line has, as the heading over them, tells none, and the model is asked`() = runTest {
        val steps = listOf("- Mix the flour", "- Rest for an hour", "- Bake until golden")
        val task = TurnTask("bei den Waffles nur zehn Minuten ruhen lassen")
        fits = listOf("Rest")

        val asked = askedOf(task, "das Ruhen", steps, steps[1], heading = "Waffles")
        assertEquals(emptyList<String>() to 1, asked to marked().size)
    }

    @Test
    fun `nothing is asked of the model when the request writes a word of the line`() = runTest {
        val asked = askedOf("make the Thursday soup a stew", "the soup", MENU, MENU[1])
        assertEquals(emptyList<String>() to 0, asked to marked().size)
    }

    @Test
    fun `a line chosen for an earlier message is in doubt when the newest names another thing`() = runTest {
        val visits = listOf("- 10:00 Fitting with Nadia", "- 12:00 Rehearsal with Pablo", "- 13:00 Lunch with Irma")
        val chosen = Chosen(PLAN, FrameEntry(visits[0]))
        val moved = TurnTask("adelanta la cita a las 9").answered("Which one?", visits[0], visits, chosen)

        val same = askedOf(moved.goingOn("y pon la cita mejor a las 8"), "la cita", visits, visits[0])
        val calls = marked().size
        val other = askedOf(moved.goingOn("y la merienda mejor a las 6"), "la merienda", visits, visits[0])

        assertEquals(listOf(emptyList<String>(), 0, visits), listOf(same, calls, other))
    }

    @Test
    fun `nothing is asked of the model when it asks something else`() = runTest {
        val end = """{"tool":"ask_user","question":"Which size?","options":["Small","Large"]}"""
        val asked = askedOf(TurnTask(SOUP), "de soep", MENU, MENU[1], end)

        assertEquals(listOf("Small", "Large") to 0, asked to marked().size)
    }

    private companion object {
        val PLAN = RelativePath("Home/Plan.md")
        const val SOUP = "maak van de soep op donderdag een stoofpot"
        const val PROPOSE = """{"tool":"propose","summary":"Ok."}"""
        val MENU = listOf("- Monday: omelette", "- Thursday: lentil soup", "- Friday: fried rice")
    }
}
