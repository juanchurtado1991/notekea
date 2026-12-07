package app.notekea.chat.domain.loop

import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The Mac's probe, 2026-12-07: the E4B made its cards again, was told to add "the next change the task asks for", and
 * drew a chart nobody asked for. A change asked again ends the turn: only the ending calls are offered next.
 */
class ChangeAgainTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(contentStore = FakeNoteContentStore())

    private val toolsets = Toolsets(
        byKind = mapOf(
            WorkKind.WRITE to listOf(
                ChangeTools.createFolder,
                ChangeTools.createNote,
                ChangeTools.append,
                ProposeTool()
            )
        )
    )

    @Test
    fun `a change asked again is offered the end alone`() = runTest {
        val (prompt, schema) = thirdStepOf(
            task = "crea una carpeta Clientes",
            call = """{"tool":"create_folder","folder":"Clientes"}"""
        )

        val told = "it was again: its result is above. The proposal holds" in prompt

        // Another change than the one made again is not offered either: the chart after the cards.
        assertEquals(
            expected = listOf(true, false),
            actual = listOf(told, "create_note" in schema)
        )
    }

    // The review of PR #167: a change refused twice is not in the proposal, and is corrected with every tool.
    @Test
    fun `a change refused again is offered the other changes still`() = runTest {
        val (_, schema) = thirdStepOf(
            task = "añade una línea a la nota Plan",
            call = """{"tool":"append","note":"Plan","text":"Una línea."}"""
        )

        val isOffered = "create_note" in schema
        assertEquals(expected = true, actual = isOffered)
    }

    // The prompt and the tools' schema of the third step, after [call] made twice.
    private suspend fun thirdStepOf(task: String, call: String): Pair<String, String> {
        val calls = ArrayDeque(
            elements = listOf(call, call, """{"tool":"propose","summary":"Done."}""")
        )

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"write","skill":"none"}"""
                asked.startsWith(prefix = CALLS) -> calls.removeFirstOrNull() ?: """{"tool":"propose"}"""
                else -> "no"
            }
        }

        loopTurn(engine = engine, cache = cache, toolsets = toolsets)(
            task = task,
            vaultPath = VAULT,
            notes = emptyList(),
            context = ActionContext(today = "2026-12-07"),
            openNote = null
        ).toList()

        val steps = engine.generated.indices.filter {
            engine.generated[it].first().text.startsWith(prefix = CALLS)
        }

        val third = steps[2]
        return engine.generated[third].last().text to engine.options[third].jsonSchema.orEmpty()
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
    }
}
