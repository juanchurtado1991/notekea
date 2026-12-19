package app.notekea.chat.domain.loop

import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.app.ShowTools
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A call the loop does not make, made again and again (the review of 2026-12-19, L4): it counts as repeated, so the
 * turn ends as one stuck on a call made again does, not after every step.
 */
class NotMadeCallsTest {
    private val engine = FakeLlmEngine()

    private val runTurn = loopTurn(
        engine = engine,
        cache = NoteTextCache(contentStore = FakeNoteContentStore()),
        toolsets = Toolsets(
            byKind = mapOf(
                WorkKind.ASK to listOf(ShowTools.of { false }.first(), AnswerTool())
            )
        )
    )

    @Test
    fun `a show that fails again and again ends the turn before its steps run out`() = runTest {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"ask","skill":"none"}"""
                asked.startsWith(prefix = CALLS) -> """{"tool":"open_note","note":"Nowhere"}"""
                else -> ""
            }
        }

        runTurn(
            task = "open my note Nowhere",
            vaultPath = VAULT,
            notes = listOf(entry(path = "Recipes/Arepas.md")),
            context = ActionContext(today = "2026-12-19", notes = listOf("Recipes/Arepas")),
            openNote = null
        ).toList()

        val calls = engine.generated.count { it.first().text.startsWith(prefix = CALLS) }

        assertEquals(
            expected = true,
            actual = calls <= MOST_CALLS,
            message = "$calls calls"
        )
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"

        // The first call, and the six it may make again before it must stop.
        const val MOST_CALLS = 7
    }
}
