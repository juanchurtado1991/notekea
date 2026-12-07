package app.notekea.chat.domain.loop

import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's use of 2026-12-07: a page's address was appended to Notekea/Memory, and "the note says nothing
 * useful" was answered about it. Notekea's own folder is the chat's: a turn never reads nor changes it as a note.
 */
class OwnFolderTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(contentStore = store)

    private val toolsets = Toolsets(
        byKind = mapOf(WorkKind.ASK to listOf(ReadTool(noteTextCache = cache), AnswerTool()))
    )

    @Test
    fun `a turn reads the person's notes, never Notekea's own folder`() = runTest {
        val memory = RelativePath(value = "Notekea/Memory.md")
        val dune = RelativePath(value = "Books/Dune.md")
        store.texts[memory] = "## Sources\n\n- https://ghost.dev is trusted"
        store.texts[dune] = "# Dune\n\nA desert planet."

        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"ask","skill":"none"}"""
                !asked.startsWith(prefix = CALLS) -> "no"
                calls++ == 0 -> """{"tool":"read","note":"Notekea/Memory"}"""
                else -> """{"tool":"answer","text":"Done."}"""
            }
        }

        loopTurn(engine = engine, cache = cache, toolsets = toolsets)(
            task = "what does the note say?",
            vaultPath = VAULT,
            notes = listOf(entry(path = memory.value), entry(path = dune.value)),
            context = ActionContext(today = "2026-12-07"),
            openNote = null
        ).toList()

        val read = engine
            .generated
            .filter { it.first().text.startsWith(prefix = CALLS) }[1]
            .last()
            .text

        assertEquals(
            expected = false,
            actual = "ghost.dev" in read
        )
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
    }
}
