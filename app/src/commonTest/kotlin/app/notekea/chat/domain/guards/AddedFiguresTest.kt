package app.notekea.chat.domain.guards

import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.app.TallyTool
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.foundOf
import app.notekea.chat.domain.turn.foundRead
import app.notekea.chat.domain.turn.foundWorked
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A figure added to a note is held back unless a tool gave it (a table's made-up total). */
class AddedFiguresTest {
    private fun stateOf(): TurnState = RulesOfApp
        .stateOf(TASK, listOf(ChangeTools.append), words = SaidWords(), today = "2026-12-14")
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

        // Held, its note is among what the turn found, as the loop adds it (batch 18y).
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

        assertEquals(
            listOf(true, true, false, false),
            held.map { it != null }
        )
    }

    // The review of 2026-12-25: the tenth page's mark was a figure no tool gave, and held the text back.
    @Test
    fun `a page's mark is no figure, and a figure beside it still is one`() {
        val held = listOf("| Paint | [@12] |", "Paint it [@1,2].", "| Paint | 9950 [@12] |").map { text ->
            AnswerFigures.heldOf(appended(text), stateOf())?.told.orEmpty()
        }

        assertEquals(
            listOf(false, false, true),
            held.map { it.isNotEmpty() }
        )

        assertEquals(true, "says 9950, which" in held.last())
    }

    // Practice web of 2026-12-17: "Plant in [Sowing Month]" went on the card beside the line that says it.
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
                    // Held, its note is among what the turn found, as the loop adds it.
                    val held = UnfilledText.heldOf(
                        appended(texts[it]),
                        state
                    )

                    held?.also { said ->
                        state.found += foundOf(said, origin = FoundOrigin.HELD)
                    } != null
                }
            )
        }

    // Practice 1 (2026-12-16): calculate gave 6290, and the answer said 3,000, held once, then said so again.
    @Test
    fun `a figure made up in an answer is held again when a tool worked one out`() {
        val sum = "calculate: (4500 + 300 + 2000 + 250) - (120 + 450 + 190) = 6290"
        val worked = foundWorked(sum)

        val answered = ToolCall(
            AnswerTool.NAME,
            mapOf(AnswerTool.TEXT to "Te quedan 3,000 en total.")
        )

        val unmade = foundOf("tally: not worked out, a difference is of 2 figures.").single()

        val (told, untold) = listOf(worked, unmade).map { result ->
            val state = stateOf().also { it.found += result }
            List(3) { AnswerFigures.heldOf(answered, state)?.told.orEmpty() }
        }

        val state = stateOf().also {
            it.found += listOf(worked, foundWorked("tally sum of 7: 7810", TallyTool.NAME))
        }

        // A conclusion with the figure still in it is not what the answer is written from; one the sum backs is.
        val concluded = listOf("Te quedan 3,000.", "Te quedan 6,290.").map {
            AnswerFigures.workedFor(it, state)
        }

        assertEquals(
            listOf(sum, null),
            concluded
        )

        assertEquals(
            listOf(2, 1, true),
            listOf(
                told.count { it.isNotEmpty() },
                untold.count { it.isNotEmpty() },
                "The tools gave: $sum." in told.first()
            )
        )
    }

    // The review of 2026-12-16: a share said as a percentage, and a figure rounded, were taken as made up.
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

        assertEquals(
            listOf(false, false, false, true, true),
            made
        )
    }

    // Held-out 2, batch 18z: held twice, the same wrong row was added the third time, tally never called.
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

    // Review of 7d2969811: another note's table gives no sums, and a total row already there is not summed again.
    @Test
    fun `the sums are of the note's own table, a total row already there left out`() {
        val trip = foundRead(
            "Trip",
            "| Item | Cost | Paid |\n|---|---|---|\n| Flat | 900 | 300 |\n| Car | 100 | 0 |"
        )

        val totalled = foundRead("Budget 2026", "$TABLE\n| Total | 7050 | 760 |")

        val sums = listOf(listOf(trip), listOf(totalled, trip)).map { found ->
            TableSums.of(MADE, "Projects/Budget 2026", found)
        }

        assertEquals(
            listOf(null, "sums of the columns of the table read: Planned 7050; Spent 760"),
            sums
        )
    }

    // Review of a8ae99e29: today's date written as a heading is no figure made up.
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
