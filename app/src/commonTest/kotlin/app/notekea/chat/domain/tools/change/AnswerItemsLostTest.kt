package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlin.test.Test
import kotlin.test.assertEquals

/** What "add them" means is everything the last answer named (the first batch's web 6, 2026-12-16). */
class AnswerItemsLostTest {
    private val answer =
        "After *Deep Work*:\n* **Digital Minimalism** (2019)\n* **Slow Productivity** (2024)\n" +
            "He also published **The Time-Block Planner** (2020)."

    private fun contextOf(answer: String?) = ToolContext(
        vaultPath = VAULT,
        notes = emptyList(),
        task = "add them to my reading list",
        openNote = null,
        lastAnswer = answer
    )

    private fun heldOf(text: String, context: ToolContext): Boolean = AnswerItemsLost.heldOf(
        step = PlannedStep(
            kind = ActionKind.APPEND_TEXT,
            fields = mapOf(ActionField.TEXT to text)
        ),
        context = context
    ) != null

    @Test
    fun `what the last answer named and the text leaves out is told once`() {
        val two = "- Digital Minimalism (2019)\n- Slow Productivity (2024)"
        val context = contextOf(answer = answer)

        assertEquals(
            expected = listOf(true, false, false, false, false),
            actual = listOf(
                heldOf(text = two, context = context),
                heldOf(text = two, context = context),
                heldOf(
                    text = "$two\n- The Time-Block Planner",
                    context = contextOf(answer = answer)
                ),
                heldOf(text = "- Digital Minimalism", context = contextOf(answer = answer)),
                heldOf(text = two, context = contextOf(answer = null))
            )
        )
    }

    // Suite3 web 5 (2026-12-16): the turn was sent off to write a note of its own.
    @Test
    fun `what a line says with words between is not told as left out`() {
        val tips =
            "1. **Regular pruning and harvesting** is best.\n2. **Remove blossoms** at once.\n" +
                "3. Give **abundant light**."

        assertEquals(
            expected = listOf(false, true),
            actual = listOf(
                "- Regular pruning and frequent harvesting.\n",
                "- Pruning.\n"
            ).map { first ->
                heldOf(
                    text = "$first- Remove blossoms as soon as they show.\n- Provide abundant light.",
                    context = contextOf(answer = tips)
                )
            }
        )
    }

    // The seventh review of 2026-12-20: the names are read as bold reads (InlineMarks.BOLD), `__Emma__` too.
    @Test
    fun `a name in bold of underscores is named too`() {
        val books = "1. __Dune__\n2. __Emma__\n3. __Ulysses__"

        assertEquals(
            expected = true,
            actual = heldOf(text = "- Dune\n- Emma", context = contextOf(answer = books))
        )
    }

    // The ninth review of 2026-12-20: a bold name was trimmed of stars only, so `**_Dune_**` was told as "_Dune_".
    @Test
    fun `a name is told as its words read, without the emphasis inside the bold`() {
        val held = AnswerItemsLost.heldOf(
            step = PlannedStep(
                kind = ActionKind.APPEND_TEXT,
                fields = mapOf(ActionField.TEXT to "- Emma\n- Ulysses")
            ),
            context = contextOf(answer = "1. **_Dune_**\n2. **Emma**\n3. **~~Ulysses~~**")
        )

        assertEquals(
            expected = true,
            actual = held?.startsWith(prefix = "The last answer also named Dune. ")
        )
    }

    // The tenth review of 2026-12-20: bold italic was read as bold, so `***Dune***` was told as "*Dune".
    @Test
    fun `a name in bold italic is told as its words`() {
        val held = AnswerItemsLost.heldOf(
            step = PlannedStep(
                kind = ActionKind.APPEND_TEXT,
                fields = mapOf(ActionField.TEXT to "- Emma\n- Ulysses")
            ),
            context = contextOf(answer = "1. ***Dune***\n2. **Emma**\n3. **Ulysses**")
        )

        assertEquals(
            expected = true,
            actual = held?.startsWith(prefix = "The last answer also named Dune. ")
        )
    }
}
