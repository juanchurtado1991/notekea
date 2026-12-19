package app.notekea.chat.domain.turn

import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.context.FittedContext
import app.notekea.chat.domain.finish.AgentFinalAnswer
import app.notekea.chat.domain.loop.LoopPrompt
import kotlin.test.Test
import kotlin.test.assertEquals

/** The typed entries answer as the text prefixes did before they were typed, a tool's bracketed note included. */
class FoundTest {
    private val entries = listOf(
        FoundOrigin.RESULT to "read \"Lease\":\nThe rent is 950.",
        FoundOrigin.RESULT to "(no note named \"Lease\")",
        FoundOrigin.HELD to "(Not done: the text leaves [Month] to be filled.)",
        FoundOrigin.HELD to "Unknown step: 7",
        FoundOrigin.WORKED to "sums of the columns of the table read: Cost 4800",
        FoundOrigin.SHARED to "(2 notes are named \"Ideas\": A/Ideas, B/Ideas.)",
        FoundOrigin.MADE_AGAIN to "(read Lease again: its result is above.)",
        FoundOrigin.UNREAD to LoopPrompt.UNREAD,
        FoundOrigin.SHOWN_AGAIN to AgentFinalAnswer.SHOWN_AGAIN + "read Lease:\n950",
        FoundOrigin.KEPT_ASIDE to ContextBudget.RECALLED + "From step 1",
        FoundOrigin.DROPPED to ContextBudget.droppedLine(count = 2),
        FoundOrigin.CUT to ContextBudget.CUT,
        FoundOrigin.NO_CHANGE to "No change was added in this turn."
    ).map { (origin, text) -> Found(text = text, origin = origin) }

    @Test
    fun `each entry is a result and bracketed as its text said`() {
        val kept = listOf(ContextBudget.RECALLED, AgentFinalAnswer.SHOWN_AGAIN)

        assertEquals(
            expected = entries.map { entry ->
                val isKept = kept.any { entry.text.startsWith(prefix = it) }
                (isKept || !entry.text.startsWith(prefix = "(")) to entry.text.startsWith(prefix = "(")
            },
            actual = entries.map {
                it.isResult to it.isBracketed
            }
        )
    }

    @Test
    fun `a fit is typed by the lines before what it kept, and a cut entry as cut`() {
        val found = foundOf("read A:\n1", "read B:\n2", "read C:\n3")

        val fitted = FittedContext(
            entries = listOf(
                "(dropped)",
                ContextBudget.RECALLED + "A",
                "read B:\n2",
                "read C" + ContextBudget.CUT
            ),
            dropped = 1
        )

        assertEquals(
            expected = listOf(
                FoundOrigin.DROPPED,
                FoundOrigin.KEPT_ASIDE,
                FoundOrigin.RESULT,
                FoundOrigin.CUT
            ),
            actual = Found.fittedOf(fitted = fitted, entries = found).map { it.origin }
        )
    }
}
