package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.actions.FoundNotes
import app.notekea.feature.chat.domain.actions.FoundRow
import app.notekea.feature.chat.domain.model.SaidWords
import app.notekea.feature.chat.domain.model.WordsQuestion
import app.notekea.feature.chat.domain.model.WordsReader
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.app.TallyTool
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.FoundOrigin
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.turn.foundOf
import app.notekea.feature.chat.domain.turn.foundRead
import app.notekea.feature.chat.domain.turn.foundWorked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class AddedFiguresTest {
    private fun stateOf(history: List<ChatExchange> = emptyList()): TurnState = RulesOfApp
        .stateOf(TASK, listOf(ChangeTools.append), words = SaidWords(), today = "2026-12-14", history = history)
        .also { it.found += foundOf(TABLE) }

    private fun appended(row: String) = ToolCall(
        ChangeTools.append.name,
        mapOf("note" to "Projects/Budget 2026", "text" to row)
    )

    @Test
    fun `a total no tool worked out is held back twice, one a tool gave is added`() {
        val made = stateOf()

        val summed = stateOf().also {
            it.found += listOf("tally sum of 4: 7050", "tally sum of 4: 760").map { sum ->
                foundWorked(sum, TallyTool.NAME)
            }
        }

        fun heldIn(state: TurnState, row: String = MADE): String? = AnswerFigures
            .heldOf(appended(row), state)
            ?.told
            ?.also { state.found += foundOf(it, origin = FoundOrigin.HELD) }

        val held = listOf(
            heldIn(made),
            heldIn(made),
            heldIn(made),
            heldIn(summed, "| Total | 7050 | 760 |")
        )

        assertEquals(listOf(true, true, false, false), held.map { it != null })
    }

    @Test
    fun `a figure is backed by the note's own written with other decimals`() {
        val state = stateOf().also { it.found += foundOf("read \"Teig\": Mehl 1.250 kg.") }

        assertEquals(
            listOf(null, true),
            listOf("Mehl: 1,25 kg", "Mehl: 1,35 kg").map { row ->
                AnswerFigures.heldOf(appended(row), state)?.told?.contains("1,35")
            }
        )
    }

    @Test
    fun `nothing is said of a sum that cannot be read whole, and the wrong total of one that can be is told`() {
        val state = stateOf().also { it.found += foundOf("read \"Dach\": 1 200, 300, 1 300, 800, 400, 450, 320.") }

        val sums = listOf(
            "1 200 + 300 = 1 500",
            "1 200 + 1 300 = 2 500",
            "300 + 1 200 = 1 500",
            "1 500 (1 200 + 300)",
            "800 + 400 = 1.2k",
            "450 + 320 = 770",
            "450 + 320 = 780",
            "450 + 320 = 780 euros"
        )

        assertEquals(
            List(6) { emptyList<String>() } + List(2) { listOf("780") },
            sums.map { AnswerFigures.madeUpIn("It is $it.", state) }
        )
    }

    @Test
    fun `a text added with words left to be filled is never added, brackets a note writes and links are not`() =
        runTest {
            val state = stateOf().also {
                it.found += foundOf("read \"Garden\": Beds [north side] by the fence.")
            }

            val texts = listOf(
                "- Tomatoes: plant in [Sowing Month].",
                "- Tomatoes: plant in [Sowing Month].",
                "- [ ] Plant on the [north side] ([site](https://a.org)), see [[Garden plan]] [1]",
                "> [!note] Plant them early",
                "Match `x [a-z]+` in:\n```toml\n[dependencies]\n```"
            )

            assertEquals(
                listOf(0, 1),
                texts.indices.filter {
                    val held = UnfilledText.heldOf(appended(texts[it]), state)

                    held?.also { said ->
                        state.found += foundOf(said, origin = FoundOrigin.HELD)
                    } != null
                }
            )
        }

    @Test
    fun `a text with words left to be filled is held each time when the words for a blank are not the person's`() =
        runTest {
            val refused = object : WordsReader {
                override suspend fun of(question: WordsQuestion, text: String): Map<String, String?> =
                    mapOf("blanks" to null)
            }

            val held = listOf(refused, null).map { words ->
                val state = RulesOfApp.stateOf(TASK, listOf(ChangeTools.append), words = words)
                List(2) { UnfilledText.heldOf(appended("- Ana: [telefone]"), state) != null }
            }

            assertEquals(listOf(listOf(true, true), listOf(true, false)), held)
        }

    @Test
    fun `a figure made up in an answer is held back twice, then gives way to the one a tool worked out`() = runTest {
        val sum = "calculate: (4500 + 300 + 2000 + 250) - (120 + 450 + 190) = 6290"

        val state = stateOf().also {
            it.found += listOf(foundWorked(sum), foundWorked("tally sum of 7: 7810", TallyTool.NAME))
        }

        val concluded = listOf("Te quedan 3,000.", "Te quedan 6,290.").map {
            AnswerFigures.workedFor(it, state)
        }

        val answered = ToolCall(AnswerTool.NAME, mapOf(AnswerTool.TEXT to "Te quedan 3,000 en total."))

        val rules = RulesOfApp.rules
        val held = List(3) { rules.heldOf(answered, state, AnswerTool())?.told.orEmpty() }

        assertEquals(
            listOf(sum, null, true, true, false),
            concluded + held.map { "the answer says 3,000, which no tool gave. The tools gave: $sum;" in it }
        )

        val added = List(3) { AnswerFigures.heldOf(appended(MADE), state)?.told.orEmpty() }

        assertEquals(listOf(true, true, false), added.map { "The tools gave: $sum;" in it })
    }

    @Test
    fun `a total no tool gave is held back in an answer and in the one beside the changes, in any language`() {
        val answers = listOf(
            ToolCall(AnswerTool.NAME, mapOf(AnswerTool.TEXT to "Insgesamt wurden 360 ausgegeben.")),
            ToolCall(ProposeTool.NAME, mapOf(ProposeTool.SUMMARY to "Done.", ProposeTool.ANSWER to "合計は360です。")),
            ToolCall(ProposeTool.NAME, mapOf(ProposeTool.SUMMARY to "The 360 are tagged."))
        )

        assertEquals(
            listOf(true, true, false),
            answers.map { "says 360, which no tool gave" in AnswerFigures.heldOf(it, stateOf())?.told.orEmpty() }
        )
    }

    @Test
    fun `a figure the notes, the task, today or a listing back is answered, and so is the number of a list's item`() {
        val state = stateOf().also {
            it.found += foundRead("Budget 2026", TABLE)
            it.turn.tables += FoundNotes(rows = List(23) { FoundRow(RelativePath("Tasks.md")) }, isTasks = true)
        }

        val answers = listOf(
            "Der Garten kostet 300, davon sind 180 übrig.",
            "In 2026 you planned 4,500 for the kitchen.",
            "Tienes 23 tareas pendientes.",
            (1..12).joinToString("\n") { "$it. Kitchen" },
            "360. Das ist alles.",
            "Tienes 24 tareas pendientes.",
            "The house was built in 1932."
        )

        assertEquals(
            listOf(false, false, false, false, true, true, true),
            answers.map { AnswerFigures.madeUpIn(it, state).isNotEmpty() }
        )
    }

    @Test
    fun `a figure the person said before backs an answer and a text added, one the chat said backs neither`() {
        val state = stateOf(listOf(ChatExchange("ich habe 85 Gäste", "Das macht 1.275 Euro."))).also {
            it.found += Found(ToolResult("append: added. Total: 415"), FoundOrigin.RESULT, appended(MADE))
        }

        val figures = listOf("85 Gäste", "1.275 Euro", "415 Euro")

        assertEquals(listOf(false, true, true), figures.map { AnswerFigures.madeUpIn(it, state).isNotEmpty() })

        assertEquals(listOf(false, true), figures.take(2).map { AnswerFigures.heldOf(appended(it), state) != null })
    }

    @Test
    fun `a figure worked out may be said rounded or as a percentage`() {
        val state = stateOf().also {
            it.found += listOf("calculate: 400 / 600 = 0.6667", "calculate: 385 / 14 = 27.5").map { sum ->
                foundWorked(sum)
            }
        }

        val made = listOf("El 67 %.", "Un 66,7 %.", "Unos 28 al mes.", "El 70 %.", "Unos 35 al mes.")
            .map {
                AnswerFigures.workedFor(conclusion = it, state = state) != null
            }

        assertEquals(listOf(false, false, false, true, true), made)
    }

    @Test
    fun `a row added under a table read is given its columns' sums, which then back it`() = runTest {
        val state = stateOf().also { it.found += foundRead("Budget 2026", TABLE) }

        val held = listOf("\n$MADE", "| Total | 7050 | 760 |").map { row ->
            RulesOfApp.rules.heldOf(appended(row), state, ChangeTools.append)?.told
        }

        assertEquals(
            listOf(true, null),
            listOf(
                "The app worked out the sums of the columns of the table read: Planned 7050; Spent 760." in
                    held.first().orEmpty(),
                held.last()
            )
        )
    }

    @Test
    fun `the sums are of the note's own table, a total row already there left out`() {
        val trip = foundRead("Trip", "| Item | Cost | Paid |\n|---|---|---|\n| Flat | 900 | 300 |\n| Car | 100 | 0 |")

        val totalled = foundRead("Budget 2026", "$TABLE\n| Total | 7050 | 760 |")

        val sums = listOf(listOf(trip), listOf(totalled, trip)).map { found ->
            TableSums.of(MADE, "Projects/Budget 2026", found)
        }

        assertEquals(listOf(null, "sums of the columns of the table read: Planned 7050; Spent 760"), sums)
    }

    @Test
    fun `an hour, a sum written out right and the count of what is listed are no figures made up`() {
        val state = stateOf().also {
            it.found.clear()
            it.found += foundRead("Reunião", "Às 10 am.\nAluguer 450.\nLuz 320.")
        }

        val eleven = (1..11).joinToString("\n") { "- Livro" }
        val four = (1..4).joinToString("\n") { "- Filme" }

        val answers = listOf(
            "A reunião é às 10:00.",
            "450 + 320 = 770",
            "450 + 320 = 780",
            "11 livros:\n$eleven",
            "11 livros:\n$eleven\n\n4 filmes:\n$four\n\n15 no total.",
            "13 livros:\n$eleven"
        )

        assertEquals(
            listOf(emptyList(), emptyList(), listOf("780"), emptyList(), emptyList(), listOf("13")),
            answers.map { AnswerFigures.madeUpIn(it, state) }
        )
    }

    @Test
    fun `a line of a note not read backs the final answer's figure, and none concluded`() {
        val line = "Garten: Zaun 640"

        val state = stateOf().also {
            it.found += Found(ToolResult("read \"Umbau\"\n$line", beside = line), FoundOrigin.RESULT)
        }

        val held = AnswerFigures.heldOf(ToolCall(AnswerTool.NAME, mapOf(AnswerTool.TEXT to "Der Zaun: 640.")), state)

        assertEquals(
            listOf<Any?>(emptyList<String>(), true),
            listOf(AnswerFigures.madeUpIn("Der Zaun: 640.", state), held != null)
        )
    }

    @Test
    fun `today written into a note is added`() {
        val held = AnswerFigures.heldOf(appended("## 2026-12-14"), stateOf())
        assertEquals(null, held)
    }

    private companion object {
        const val TASK = "ok ponle un total a la tabla"
        const val MADE = "| Total | 2950 | 360 |"

        const val TABLE = "| Item | Planned | Spent |\n|---|---|---|\n| Kitchen | 4500 | 0 |\n" +
            "| Garden | 300 | 120 |\n| Travel | 2000 | 450 |\n| Books | 250 | 190 |"
    }
}
