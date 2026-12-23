package app.notekea.chat.domain.context

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.LoopPrompt
import app.notekea.chat.domain.loop.StepLoop
import app.notekea.chat.domain.loop.loopToolsets
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmModelInfo
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A file dropped on the chat beside the real prompt of a turn: what the turn finds still has room in it. */
class AttachedFileRoomTest {
    private val engine = FakeLlmEngine()

    private fun withContext(tokens: Int) {
        engine.readiness = Outcome.Success(LlmModelInfo(contextTokens = tokens))
    }

    @Test
    fun `beside a long file a note the turn reads is given whole`() = runTest {
        withContext(WIDE)
        val file = AttachedFile.fitting("Libro.txt", "palabra ".repeat(3_000), engine)
        val task = TurnTask("Compare it with my notes", file.text)
        val system = LoopPrompt.system(loopToolsets().of(WorkKind.WRITE, task, true), null, null)
        val context = ActionContext("2026-12-22", notes = List(120) { "Projects/Some note of mine $it" })

        val budget = ContextBudget(
            engine,
            ModelProfile.of(engine).loopTokens,
            LoopPrompt.fixedOf(system, task.text, context),
            StepLoop.RETRY_TOKENS + WORK_TOKENS
        )

        val found = listOf("a ".repeat(FOUND_CHARS / 2))
        assertEquals(listOf(found, listOf(true)), listOf(budget.fit(found).entries, listOf(file.isCut)))
    }

    @Test
    fun `a file with room to spare goes whole, and a short one is not even counted`() = runTest {
        withContext(WIDE)
        val counted = mutableListOf<Int>()

        engine.tokensOf = {
            counted += it.length
            it.length / 4
        }

        val texts = listOf("a".repeat(2_000), "b".repeat(9_000))
        val files = texts.map { AttachedFile.fitting("Clase.txt", it, engine) }

        assertEquals(
            listOf(texts, listOf(false, false), listOf(9_000)),
            listOf(files.map { it.text }, files.map { it.isCut }, counted)
        )
    }

    @Test
    fun `in the smallest context a file's start still goes, in the model's own tokens`() = runTest {
        withContext(NARROW)
        engine.tokensOf = { it.length / 2 }
        val file = AttachedFile.fitting("Clase.txt", "a".repeat(9_000), engine)
        assertTrue(file.isCut && engine.countTokens(file.text) in 500..512)
    }

    private companion object {
        const val WIDE = 16_384
        const val NARROW = 4_096
        const val WORK_TOKENS = 300
        const val FOUND_CHARS = 4_000
    }
}
