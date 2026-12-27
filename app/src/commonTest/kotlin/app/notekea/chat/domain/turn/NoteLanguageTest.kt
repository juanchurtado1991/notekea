package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.frame.candidate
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
 * A request in another language than its note writes no word of the line it changes (the conversations of 2026-12-27):
 * the rule judges by what it says in the note's, and the person is asked only when that tells no line either.
 */
class NoteLanguageTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()

    // The basic form the model writes of each word; of any other, the word itself.
    private var forms = emptyMap<String, String>()

    // What it writes instead, when that is no form of each.
    private var formsReply: String? = null

    // The options asked with when the turn on [request], its thing said by [words], changes [line] of [lines] and ends
    // on [end]; none when the card is shown. The model names the languages as [languages], the note's first, and says
    // it as [said].
    private suspend fun askedOf(
        request: String,
        words: String,
        lines: List<String>,
        line: String,
        languages: Pair<String, String>,
        said: String
    ): List<String> = askedOf(TurnTask(request), words, lines, line, languages, said)

    private suspend fun askedOf(
        task: TurnTask,
        words: String,
        lines: List<String>,
        line: String,
        languages: Pair<String, String>,
        said: String,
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
                prompt == FramePrompts.LANGUAGES -> """{"note":"${languages.first}","request":"${languages.second}"}"""
                prompt == FramePrompts.TRANSLATE -> said
                prompt == FramePrompts.FORMS -> formsReply ?: formsOf(messages.last().text)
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

    // The reply that gives the form of each word of [asked], by its number.
    private fun formsOf(asked: String): String = Regex("(\\d+): \"([^\"]+)\"")
        .findAll(asked)
        .joinToString(",", "{", "}") { found ->
            val (number, word) = found.destructured
            "\"$number\":\"${forms[word] ?: word}\""
        }

    // What the model was asked by [prompt], the request it was given with it.
    private fun toldBy(prompt: String): List<String> =
        engine.generated.filter { it.first().text == prompt }.map { it.last().text }

    private suspend fun askedOfSoup(said: String, note: String = "English"): List<String> =
        askedOf(SOUP, "de soep", MENU, MENU[1], note to "Dutch", said)

    @Test
    fun `a line is told by the request in the language of its note, both ways, and nothing is asked`() = runTest {
        val tasks = listOf("- [ ] Renew the passport", "- [ ] Water the plants")
        val steps = listOf("- Mezclar la harina", "- Hornear la masa cuarenta minutos", "- Dejar enfriar")

        val asked = listOf(
            askedOfSoup(THURSDAY),
            askedOf(
                "borra lo de renovar el pasaporte",
                "renovar el pasaporte",
                tasks,
                tasks[0],
                "English" to "Spanish",
                """{"request":"delete the one about renewing the passport","words":"renewing the passport"}"""
            ),
            askedOf(
                "cut the baking to twenty minutes",
                "the baking",
                steps,
                steps[1],
                "Spanish" to "English",
                """{"request":"baja a veinte minutos lo de hornear","words":"lo de hornear"}"""
            )
        )

        assertEquals(List(3) { emptyList() }, asked)
    }

    @Test
    fun `a thing no line writes in any language is asked about`() = runTest {
        val visits = listOf("- 10:00 Carla", "- 12:00 Berta")
        val said = """{"request":"move the appointment to 4pm","words":"the appointment"}"""

        val asked = askedOf("mueve la cita a las 4", "la cita", visits, visits[0], "English" to "Spanish", said)

        assertEquals(listOf(visits, 1), listOf(asked, toldBy(FramePrompts.TRANSLATE).size))
    }

    // The review of 2026-12-27: the only line that writes a tomato was asked about, after a translation.
    @Test
    fun `a line that writes the thing in another form is it when both have one basic form, in no other language`() = runTest {
        val shop = listOf("- Tomate 2 kg", "- Pan 1")
        val plants = listOf("- tomato, basil", "- tomatoes, mint")
        val calls = listOf("- Anruf Paula", "- Termin Uwe")
        forms = mapOf("tomates" to "tomate", "tomatoes" to "tomato", "Paulas" to "Paula")

        val asked = listOf(
            askedOf("cambia los tomates a 3 kg", "los tomates", shop, shop[0], "Spanish" to "Spanish", ""),
            askedOf(
                "water the tomatoes with basil plants",
                "tomatoes with basil plants",
                plants,
                plants[0],
                "English" to "English",
                ""
            ),
            askedOf("streich Paulas Anruf", "Paulas Anruf", calls, calls[0], "German" to "German", "")
        )

        assertEquals(
            listOf(List(3) { emptyList<String>() }, 3, 0),
            listOf(asked, toldBy(FramePrompts.FORMS).size, toldBy(FramePrompts.LANGUAGES).size)
        )
    }

    @Test
    fun `a form missing, empty or unread leaves the question, in any language`() = runTest {
        val shop = listOf("- Tomate 2 kg", "- Pan 1")
        val calls = listOf("- Anruf Paula", "- Termin Uwe")

        val asked = listOf("", "tomate", """{"1":"tomate"}""", """{"1":"","2":""}""").map { reply ->
            formsReply = reply

            listOf(
                askedOf("cambia los tomates a 3 kg", "los tomates", shop, shop[0], "Spanish" to "Spanish", ""),
                askedOf("streich Paulas Anruf", "Paulas Anruf", calls, calls[0], "German" to "German", "")
            )
        }

        assertEquals(List(4) { listOf(shop, calls) }, asked)
    }

    // As it was measured: the capitals and the accents say what a word is, and a line shown is not needed.
    @Test
    fun `the forms are asked of the words as written, the request's in it and the note's alone, in its language too`() =
        runTest {
            val calls = listOf("- Anruf Paula", "- Termin Uwe")
            val meetings = listOf("- Reuniones de ventas", "- Comida")
            val said = """{"request":"cancela la Reunión","words":"la Reunión"}"""

            askedOf("streich Paulas Anruf", "Paulas Anruf", calls, calls[0], "German" to "German", "")
            askedOf("cancel the assembly", "the assembly", meetings, meetings[0], "Spanish" to "English", said)

            assertEquals(
                listOf(
                    "1: \"Paulas\", in: streich Paulas Anruf\n2: \"Paula\"",
                    "1: \"Reunión\", in: cancela la Reunión\n2: \"Reuniones\""
                ),
                toldBy(FramePrompts.FORMS)
            )
        }

    // The most serious of a cold reading of 2026-12-27: Luisa's line was changed for "luis", and nobody was asked.
    @Test
    fun `a line with another name alike the one said is asked about, in any language`() = runTest {
        val visits = listOf("- Luisa 10:00", "- Marta 12:00")
        val calls = listOf("- anruf paula", "- einkauf")

        assertEquals(
            listOf(visits, calls),
            listOf(
                askedOf("move luis to 11:00", "luis", visits, visits[0], "English" to "English", ""),
                askedOf("streich den anruf von paul", "den anruf von paul", calls, calls[0], "German" to "German", "")
            )
        )
    }

    // A word said in the note's language is told as the person's own are.
    @Test
    fun `a line that writes a word of its note's language as it is said is it, and one that inflects it is asked`() =
        runTest {
            val orders = listOf("- Order 12: Marta", "- Orders for June", "- Lunch with Leo")
            val bills = listOf("- Rechnung Strom", "- Rechnungen 2026", "- Miete")
            val order = """{"request":"cancel the order","words":"the order"}"""
            val bill = """{"request":"streich die Rechnung","words":"die Rechnung"}"""
            forms = mapOf("Orders" to "order", "Rechnungen" to "Rechnung")

            suspend fun asked(line: Int) = listOf(
                askedOf("anula el pedido", "el pedido", orders, orders[line], "English" to "Spanish", order),
                askedOf("cancel the bill", "the bill", bills, bills[line], "German" to "English", bill)
            )

            assertEquals(
                listOf(List(2) { emptyList() }, listOf(orders.take(2), bills.take(2))),
                listOf(asked(0), asked(1))
            )
        }

    // "Visita" is alike "visit" by chance: it tells no line, and the note's language does.
    @Test
    fun `a line that writes a word of the request only alike is told by the language of its note`() = runTest {
        val visits = listOf("- Visit of the plumber", "- Visit to Ana")
        val said = """{"request":"cancel the plumber's visit","words":"the plumber's visit"}"""

        val asked = listOf(
            Triple("anula la visita del fontanero", "la visita del fontanero", "Spanish"),
            Triple("annule la visite du plombier", "la visite du plombier", "French")
        ).map { (request, words, language) ->
            askedOf(request, words, visits, visits[0], "English" to language, said)
        }

        assertEquals(List(2) { emptyList() }, asked)
    }

    @Test
    fun `a reply that is empty or cannot be read leaves the question`() = runTest {
        val replies = listOf(
            "",
            "the soup",
            """{"request":"","words":"the soup"}""",
            """{"request":"make a stew of the soup on Thursday","words":""}"""
        )

        assertEquals(List(4) { MENU }, replies.map { askedOfSoup(it) })
        assertEquals(MENU, askedOfSoup(THURSDAY, note = ""))
    }

    @Test
    fun `the model says the request without the lines, and only in a language that is another`() = runTest {
        askedOfSoup(THURSDAY)
        val told = toldBy(FramePrompts.TRANSLATE)
        askedOfSoup(THURSDAY, note = "Dutch")

        assertEquals(
            listOf(true, false, 1, 2),
            listOf(
                SOUP in told.single(),
                MENU.any { it in told.single() },
                toldBy(FramePrompts.TRANSLATE).size,
                toldBy(FramePrompts.LANGUAGES).size
            )
        )
    }

    // The conversations of 2026-12-27: the note's title, in every label, passed for a word of the line changed.
    @Test
    fun `a word that every line has, as the heading over them, tells none, and the language is asked`() = runTest {
        val steps = listOf("- Mix the flour", "- Rest for an hour", "- Bake until golden")

        val asked = askedOf(
            TurnTask("bei den Waffles nur zehn Minuten ruhen lassen"),
            "das Ruhen",
            steps,
            steps[1],
            "English" to "German",
            """{"request":"let the Waffles rest for ten minutes only","words":"the rest"}""",
            heading = "Waffles"
        )

        assertEquals(listOf(emptyList<String>(), 1), listOf(asked, toldBy(FramePrompts.TRANSLATE).size))
    }

    @Test
    fun `no language is asked about when the request writes a word of the line`() = runTest {
        val said = "make the Thursday soup a stew"
        val asked = askedOf(said, "the soup", MENU, MENU[1], "English" to "English", THURSDAY)

        assertEquals(listOf(emptyList<String>(), 0), listOf(asked, toldBy(FramePrompts.LANGUAGES).size))
    }

    // A review of 2026-12-27: the clicks of every message were taken again once the request was translated.
    @Test
    fun `a line chosen for an earlier message is in doubt when the newest names another thing`() = runTest {
        val visits = listOf("- 10:00 Fitting with Nadia", "- 12:00 Rehearsal with Pablo", "- 13:00 Lunch with Irma")
        val chosen = Chosen(PLAN, FrameEntry(visits[0]))
        val moved = TurnTask("adelanta la cita a las 9").answered("Which one?", visits[0], visits, chosen)

        suspend fun askedNext(message: String, words: String, said: String) =
            askedOf(moved.goingOn(message), words, visits, visits[0], "English" to "Spanish", said)

        val same = askedNext("y pon la cita mejor a las 8", "la cita", """{"request":"at 8","words":"at 8"}""")
        val isTranslated = toldBy(FramePrompts.LANGUAGES).isNotEmpty()

        val snack = """{"request":"and the snack better at 6","words":"the snack"}"""
        val other = askedNext("y la merienda mejor a las 6", "la merienda", snack)

        assertEquals(listOf(emptyList<String>(), false, visits), listOf(same, isTranslated, other))
    }

    @Test
    fun `the capital that opens the words said in the note's language makes no name of them`() = runTest {
        val visits = listOf("- 10:00 The plumber", "- 12:00 Berta")
        val said = """{"request":"Move the appointment to 4pm","words":"The appointment"}"""

        val asked = askedOf("mueve la cita a las 4", "la cita", visits, visits[0], "English" to "Spanish", said)

        assertEquals(visits, asked)
    }

    @Test
    fun `no language is asked about when the model asks something else`() = runTest {
        val end = """{"tool":"ask_user","question":"Which size?","options":["Small","Large"]}"""
        val asked = askedOf(TurnTask(SOUP), "de soep", MENU, MENU[1], "English" to "Dutch", THURSDAY, end)

        assertEquals(listOf(listOf("Small", "Large"), 0), listOf(asked, toldBy(FramePrompts.LANGUAGES).size))
    }

    private companion object {
        val PLAN = RelativePath("Home/Plan.md")
        const val SOUP = "maak van de soep op donderdag een stoofpot"
        const val THURSDAY = """{"request":"make a stew of the soup on Thursday","words":"the soup"}"""
        const val PROPOSE = """{"tool":"propose","summary":"Ok."}"""
        val MENU = listOf("- Monday: omelette", "- Thursday: lentil soup", "- Friday: fried rice")
    }
}
