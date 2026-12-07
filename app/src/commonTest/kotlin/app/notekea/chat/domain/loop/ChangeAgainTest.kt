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
 * drew a chart nobody asked for. A change asked again is told to end the turn first.
 */
class ChangeAgainTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(contentStore = FakeNoteContentStore())

    private val toolsets = Toolsets(
        byKind = mapOf(WorkKind.WRITE to listOf(ChangeTools.createFolder, ProposeTool()))
    )

    @Test
    fun `a change asked again is told to call propose`() = runTest {
        val calls = ArrayDeque(
            elements = listOf(
                """{"tool":"create_folder","folder":"Clientes"}""",
                """{"tool":"create_folder","folder":"Clientes"}""",
                """{"tool":"propose","summary":"A folder Clientes."}"""
            )
        )

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"write","skill":"none"}"""
                asked.startsWith(prefix = CALLS) -> calls.removeFirst()
                else -> "no"
            }
        }

        loopTurn(engine = engine, cache = cache, toolsets = toolsets)(
            task = "crea una carpeta Clientes",
            vaultPath = VAULT,
            notes = emptyList(),
            context = ActionContext(today = "2026-12-07"),
            openNote = null
        ).toList()

        val prompts = engine.generated.filter { it.first().text.startsWith(prefix = CALLS) }
        val told = "it was again: its result is above. Call propose now" in prompts[2].last().text

        assertEquals(expected = true, actual = told)
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
    }
}
