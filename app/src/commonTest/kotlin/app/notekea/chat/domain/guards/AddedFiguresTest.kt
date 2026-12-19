package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnSetup
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.foundOf
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 2, batch 18u: "ok ponle un total a la tabla" added "| Total | 2950 | 360 |" under a table whose columns
 * sum 7050 and 760, and again once held (18w). A figure added to a note is held back unless a tool gave it.
 */
class AddedFiguresTest {
    private fun stateOf(): TurnState = TurnState(
        task = TASK,
        context = ActionContext(today = "2026-12-14"),
        system = "",
        tools = ToolRegistry(tools = listOf(ChangeTools.append)),
        turn = TurnSetup.contextOf(
            task = TASK,
            vaultPath = VAULT,
            notes = emptyList(),
            today = "2026-12-14",
            remembered = emptyList(),
            openNote = null,
            words = SaidWords()
        ),
        budget = ContextBudget(
            llmEngine = FakeLlmEngine(),
            tokens = TOKENS,
            fixed = "",
            replyTokens = 0
        )
    ).also { it.found += foundOf(TABLE) }

    private fun appended(row: String) = ToolCall(
        name = ChangeTools.append.name,
        arguments = mapOf("note" to "Projects/Budget 2026", "text" to row)
    )

    @Test
    fun `a total no tool worked out is held back twice, one a tool gave is added`() {
        val made = stateOf()

        val summed = stateOf().also {
            it.found += foundOf("tally sum of 4: 7050\ntally sum of 4: 760")
        }

        // Held, its note is among what the turn found, as the loop adds it (batch 18y).
        fun heldIn(state: TurnState): String? = AnswerFigures
            .heldOf(call = appended(row = MADE), state = state)
            ?.also { state.found += foundOf(it, origin = FoundOrigin.HELD) }

        val held = listOf(
            heldIn(state = made),
            heldIn(state = made),
            heldIn(state = made),
            AnswerFigures.heldOf(call = appended(row = "| Total | 7050 | 760 |"), state = summed)
        )

        assertEquals(
            expected = listOf(true, true, false, false),
            actual = held.map { it != null }
        )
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
                expected = listOf(0, 1),
                actual = texts.indices.filter {
                    // Held, its note is among what the turn found, as the loop adds it.
                    val held = UnfilledText.heldOf(
                        call = appended(row = texts[it]),
                        state = state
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

        val answered = ToolCall(
            name = AnswerTool.NAME,
            arguments = mapOf(AnswerTool.TEXT to "Te quedan 3,000 en total.")
        )

        val unmade = "tally: not worked out, a difference is of 2 figures."

        val (told, untold) = listOf(sum, unmade).map { result ->
            val state = stateOf().also { it.found += foundOf(result) }
            List(size = 3) { AnswerFigures.heldOf(call = answered, state = state).orEmpty() }
        }

        val state = stateOf().also { it.found += foundOf(sum, "tally sum of 7: 7810") }

        // A conclusion with the figure still in it is not what the answer is written from; one the sum backs is.
        val concluded = listOf("Te quedan 3,000.", "Te quedan 6,290.").map {
            AnswerFigures.workedFor(conclusion = it, state = state)
        }

        assertEquals(
            expected = listOf(sum, null),
            actual = concluded
        )

        assertEquals(
            expected = listOf(2, 1, true),
            actual = listOf(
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
            it.found += foundOf("calculate: 400 / 600 = 0.6667", "calculate: 385 / 14 = 27.5")
        }

        val made =
            listOf("El 67 %.", "Un 66,7 %.", "Unos 28 al mes.", "El 70 %.", "Unos 35 al mes.")
                .map {
                    AnswerFigures.workedFor(conclusion = it, state = state) != null
                }

        assertEquals(
            expected = listOf(false, false, false, true, true),
            actual = made
        )
    }

    // Held-out 2, batch 18z: held twice, the same wrong row was added the third time, tally never called.
    @Test
    fun `a row added under a table read is given its columns' sums, which then back it`() {
        val state = stateOf().also { it.found += foundOf("read \"Budget 2026\":\n$TABLE") }
        val held = AnswerFigures.heldOf(call = appended(row = "\n$MADE"), state = state).orEmpty()

        assertEquals(
            expected = listOf(true, null),
            actual = listOf(
                "The app worked out the sums of the columns of the table read: Planned 7050; Spent 760." in held,
                AnswerFigures.heldOf(call = appended(row = "| Total | 7050 | 760 |"), state = state)
            )
        )
    }

    // Review of 7d2969811: another note's table gives no sums, and a total row already there is not summed again.
    @Test
    fun `the sums are of the note's own table, a total row already there left out`() {
        val trip =
            "read \"Trip\":\n| Item | Cost | Paid |\n|---|---|---|\n| Flat | 900 | 300 |\n| Car | 100 | 0 |"

        val totalled = "read \"Budget 2026\":\n$TABLE\n| Total | 7050 | 760 |"

        val sums = listOf(listOf(trip), listOf(totalled, trip)).map { found ->
            TableSums.of(text = MADE, note = "Projects/Budget 2026", found = found)
        }

        assertEquals(
            expected = listOf(null, "sums of the columns of the table read: Planned 7050; Spent 760"),
            actual = sums
        )
    }

    // Review of a8ae99e29: today's date written as a heading is no figure made up.
    @Test
    fun `today written into a note is added`() {
        val held = AnswerFigures.heldOf(call = appended(row = "## 2026-12-14"), state = stateOf())
        assertEquals(expected = null, actual = held)
    }

    private companion object {
        const val TASK = "ok ponle un total a la tabla"
        const val MADE = "| Total | 2950 | 360 |"
        const val TOKENS = 4_096

        const val TABLE = "| Item | Planned | Spent |\n|---|---|---|\n| Kitchen | 4500 | 0 |\n" +
            "| Garden | 300 | 120 |\n| Travel | 2000 | 450 |\n| Books | 250 | 190 |"
    }
}
