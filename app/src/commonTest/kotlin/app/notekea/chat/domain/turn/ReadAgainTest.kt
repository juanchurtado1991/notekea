package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.context.FakeStepMemory
import app.notekea.chat.domain.finish.AgentFinalAnswer
import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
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

/** A note read again once its text no longer fits the model's context, or by a section "none", is given whole. */
class ReadAgainTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val runTurn = loopTurn(
        engine,
        cache,
        Toolsets(mapOf(WorkKind.ASK to listOf(ReadTool(cache), AnswerTool()))),
        stepMemory = FakeStepMemory()
    )

    @Test
    fun `a note read again after another took its place is shown whole, not said to be above`() = runTest {
        // One such note fits the turn's context, and two do not.
        val room = ModelProfile.of(engine).loopTokens
        engine.tokensOf = { text -> text.windowed(HEAVY.length).count { it == HEAVY } * room * 2 / 5 }

        val notes = listOf("Lease", "Rules", "Bills").map { name ->
            store.texts[RelativePath("$name.md")] = "$name says $HEAVY."
            entry("$name.md")
        }

        engine.scriptTurn(
            """{"tool":"read","note":"Lease"}""",
            """{"tool":"read","note":"Rules"}""",
            """{"tool":"read","note":"Bills"}""",
            """{"tool":"read","note":"Lease"}""",
            """{"tool":"answer","text":"It says so."}""",
            """{"tool":"answer","text":"It says so."}"""
        )

        runTurn(TurnTask("what does the lease say?"), VAULT, notes, ActionContext("2026-11-16"), null).toList()

        val prompts = engine.generated
            .filter { it.first().text.startsWith(LOOP_PROMPT) }
            .map { it.last().text }

        val again = AgentFinalAnswer.SHOWN_AGAIN
        assertEquals(
            listOf(false, true, true),
            listOf(again in prompts[3], again in prompts[4], "Lease says $HEAVY" in prompts[4].substringAfter(again))
        )
    }

    // The opinions of 2026-12-27: `read` was given the section "none", which no note has.
    @Test
    fun `a section written none is none, and the note is read whole`() = runTest {
        store.texts[RelativePath("Lease.md")] = "# Lease\n\nTwo months' notice."

        engine.scriptTurn(
            """{"tool":"read","note":"Lease","section":"none"}""",
            """{"tool":"answer","text":"Two months."}"""
        )

        val steps = runTurn(
            TurnTask("what notice does the lease ask?"),
            VAULT,
            listOf(entry("Lease.md")),
            ActionContext("2026-11-16"),
            null
        ).toList()

        assertEquals(listOf("Lease"), steps.filterIsInstance<AgentStep.Moving>().map { it.target })
    }

    private companion object {
        const val HEAVY = "heavy"
    }
}
