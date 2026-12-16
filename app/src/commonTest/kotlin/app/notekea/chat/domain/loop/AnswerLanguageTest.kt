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
import kotlin.test.assertTrue

/**
 * The developer's use of 2026-12-07: "viste en github?", in a chat in Spanish, was answered "Eu vi no GitHub.". The
 * answer is written in the language the code tells from the chat, not one the model guesses from a short message.
 */
class AnswerLanguageTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(contentStore = store)

    private val toolsets = Toolsets(
        byKind = mapOf(WorkKind.ASK to listOf(ReadTool(noteTextCache = cache), AnswerTool()))
    )

    @Test
    fun `the answer is asked in the chat's language`() = runTest {
        val ghost = RelativePath(value = "Ghost.md")
        store.texts[ghost] = "# Ghost\n\nThe code is on GitHub."

        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"ask","skill":"none"}"""
                asked.startsWith(prefix = "Say how much of what the task asks") -> """{"holds":"all"}"""
                asked.startsWith(prefix = WRITE) -> "Sí, está en GitHub."
                !asked.startsWith(prefix = CALLS) -> "no"
                calls++ == 0 -> """{"tool":"read","note":"Ghost"}"""
                else -> """{"tool":"answer","text":"Sí."}"""
            }
        }

        loopTurn(engine = engine, cache = cache, toolsets = toolsets)(
            task = "viste en github?",
            vaultPath = VAULT,
            notes = listOf(entry(path = ghost.value)),
            context = ActionContext(today = "2026-12-07", language = "Spanish"),
            openNote = null
        ).toList()

        val written = engine
            .generated
            .first { it.first().text.startsWith(prefix = WRITE) }
            .first()
            .text

        assertTrue(actual = "in Spanish." in written)
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val WRITE = "Write the answer to the task"
    }
}
