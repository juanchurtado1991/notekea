package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The developer's use of 2026-12-07: "viste en github?", in a chat in Spanish, was answered "Eu vi no GitHub.". The
 * answer is written in the language the code tells from the chat, not one the model guesses from a short message.
 */
class AnswerLanguageTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(store)

    private val toolsets = Toolsets(
        mapOf(WorkKind.ASK to listOf(ReadTool(cache), AnswerTool()))
    )

    @Test
    fun `the answer is asked in the chat's language`() = runTest {
        val ghost = RelativePath("Ghost.md")
        store.texts[ghost] = "# Ghost\n\nThe code is on GitHub."

        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You say how a request") -> """{"work":"ask","skill":"none"}"""
                asked.startsWith("Say how much of what the task asks") -> """{"holds":"all"}"""
                asked.startsWith(WRITE) -> "Sí, está en GitHub."
                !asked.startsWith(CALLS) -> "no"
                calls++ == 0 -> """{"tool":"read","note":"Ghost"}"""
                else -> """{"tool":"answer","text":"Sí."}"""
            }
        }

        loopTurn(engine = engine, cache = cache, toolsets = toolsets)(
            "viste en github?",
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
        const val CALLS = "You work on a task in the person's notes"
        const val WRITE = "Write the answer to the task"
    }
}
