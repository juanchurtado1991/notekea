package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeWordForms
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notekea's own folder is the chat's: a turn never reads nor changes it as a note. */
class OwnFolderTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(store)

    private val toolsets = Toolsets(
        mapOf(WorkKind.ASK to listOf(ReadTool(cache, FakeWordForms()), AnswerTool()))
    )

    @Test
    fun `a turn reads the person's notes, never Notekea's own folder`() = runTest {
        val memory = RelativePath("Notekea/Memory.md")
        val dune = RelativePath("Books/Dune.md")
        store.texts[memory] = "## Sources\n\n- https://ghost.dev is trusted"
        store.texts[dune] = "# Dune\n\nA desert planet."

        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                !asked.startsWith(LOOP_PROMPT) -> "no"
                calls++ == 0 -> """{"tool":"read","note":"Notekea/Memory"}"""
                else -> """{"tool":"answer","text":"Done."}"""
            }
        }

        loopTurn(engine = engine, cache = cache, toolsets = toolsets)(
            TurnTask("what does the note say?"),
            VAULT,
            listOf(entry(memory.value), entry(dune.value)),
            ActionContext("2026-12-07"),
            null
        ).toList()

        val read = engine
            .generated
            .filter { it.isLoopCall() }[1]
            .last()
            .text

        assertEquals(
            false,
            "ghost.dev" in read
        )
    }
}
