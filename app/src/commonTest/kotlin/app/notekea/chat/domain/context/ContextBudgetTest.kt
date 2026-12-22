package app.notekea.chat.domain.context

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmModelInfo
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What a turn's prompt holds, counted in tokens (`docs/agent-loop.md`, step 2). The fake model counts four
 * characters a token, so an entry of 400 characters is 100 tokens.
 */
class ContextBudgetTest {
    private val engine = FakeLlmEngine()
    private val entries = (1..10).map { "$it".padEnd(400, 'x') }

    private fun budget(tokens: Int) = ContextBudget(
        engine,
        tokens,
        "The task.",
        100
    )

    @Test
    fun `everything is kept while it fits`() = runTest {
        assertEquals(
            entries,
            budget(tokens = 2_000).fit(entries).entries
        )
    }

    @Test
    fun `the oldest go first, whole and several at once, with a line saying so, and the newest always stays`() =
        runTest {
            val fitted = budget(tokens = 710).fit(entries).entries

            val alone = budget(tokens = 310).fit(entries).entries

            assertEquals(
                listOf(
                    listOf(ContextBudget.droppedLine(6)) + entries.takeLast(4),
                    listOf(ContextBudget.droppedLine(9), entries.last())
                ),
                listOf(fitted, alone)
            )
        }

    // The bug hunt of 2026-11-17 (E4): the newest alone over the room was sent whole, and the call overflowed.
    @Test
    fun `the newest alone over the room is cut to it, its start kept`() = runTest {
        val fitted = budget(tokens = 250).fit(entries).entries
        val newest = fitted.last()
        val room = 250 - engine.countTokens("The task.") - 100

        assertEquals(
            listOf(true, true, true),
            listOf(
                newest.endsWith(ContextBudget.CUT),
                entries.last().startsWith(newest.removeSuffix(ContextBudget.CUT)),
                fitted.sumOf { engine.countTokens(it) } <= room
            )
        )
    }

    @Test
    fun `what was dropped stays dropped, so the prompt's start does not change at every move`() = runTest {
        val budget = budget(710)
        val first = budget.fit(entries)

        val next = budget.fit(
            entries + "11".padEnd(400, 'x'),
            first.dropped
        )

        assertEquals(
            first.entries.take(5),
            next.entries.take(5)
        )
    }

    @Test
    fun `a model's profile gives the loop its tokens, never more than is read in some seconds`() = runTest {
        engine.readiness = Outcome.Success(
            LlmModelInfo(contextTokens = 16_384)
        )

        val wide = ModelProfile.of(engine)
        engine.readiness = Outcome.Failure(LlmError.NoModel)

        assertEquals(
            listOf(16_384 to 8_192, 4_096 to 4_096),
            listOf(
                wide.contextTokens to wide.loopTokens,
                ModelProfile.of(llmEngine = engine).let {
                    it.contextTokens to it.loopTokens
                }
            )
        )
    }
}
