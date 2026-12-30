package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class AnswerLanguageTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(store)

    private val toolsets = Toolsets(mapOf(WorkKind.ASK to listOf(ReadTool(cache), AnswerTool())))

    @Test
    fun `the answer is asked in the chat's language`() = runTest {
        val ghost = RelativePath("Ghost.md")
        store.texts[ghost] = "# Ghost\n\nThe code is on GitHub."

        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith("Say how much of what the task asks") -> """{"holds":"all"}"""
                asked.startsWith(WRITE) -> "Sí, está en GitHub."
                !asked.startsWith(LOOP_PROMPT) -> "no"
                calls++ == 0 -> """{"tool":"read","note":"Ghost"}"""
                else -> """{"tool":"answer","text":"Sí."}"""
            }
        }

        loopTurn(engine = engine, cache = cache, toolsets = toolsets)(
            TurnTask("viste en github?"),
            VAULT,
            listOf(entry(ghost.value)),
            ActionContext("2026-12-07", language = "Spanish"),
            null
        ).toList()

        val written = engine
            .generated
            .first { it.first().text.startsWith(WRITE) }
            .first()
            .text

        assertTrue("in Spanish." in written)
    }

    private companion object {
        const val WRITE = "Write the answer to the task"
    }
}
