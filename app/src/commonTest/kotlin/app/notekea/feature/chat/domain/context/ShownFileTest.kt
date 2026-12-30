package app.notekea.feature.chat.domain.context

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.loop.LoopPrompt
import app.notekea.feature.chat.domain.loop.StepLoop
import app.notekea.feature.chat.domain.loop.loopToolsets
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ShownFileTest {
    private val engine = FakeLlmEngine()
    private val asked = TurnTask("Compare it with my notes")
    private val system = LoopPrompt.system(loopToolsets().of(WorkKind.WRITE, asked, true), null, null)
    private val context = ActionContext("2026-12-22", notes = List(120) { "Projects/Some note of mine $it" })

    private fun fixedOf(task: TurnTask) = LoopPrompt.fixedOf(system, task.text, context)

    private suspend fun shown(file: String, tokens: Int) =
        ShownFile.of(file, fixedOf(asked), REPLY_TOKENS, tokens, engine)

    @Test
    fun `beside a long file, said to be cut, a note the turn reads is given whole`() = runTest {
        val shown = shown("palabra ".repeat(2_000), WIDE)
        val budget = ContextBudget(engine, WIDE, fixedOf(asked.copy(file = shown)), REPLY_TOKENS)
        val found = listOf("a ".repeat(2_000))
        assertEquals(listOf(found, true), listOf(budget.fit(found).entries, shown.endsWith(ContextBudget.CUT)))
    }

    @Test
    fun `a file with room to spare is shown whole`() = runTest {
        val file = "palabra ".repeat(1_000)
        assertEquals(file, shown(file, WIDE))
    }

    @Test
    fun `in the smallest context a file's start is still shown, in the model's own tokens`() = runTest {
        engine.tokensOf = { it.length / 2 }
        val start = shown("a".repeat(9_000), NARROW).removeSuffix(ContextBudget.CUT)
        assertTrue(engine.countTokens(start) in 500..512)
    }

    private companion object {
        const val WIDE = 8_192
        const val NARROW = 4_096
        const val REPLY_TOKENS = StepLoop.RETRY_TOKENS + 300
    }
}
