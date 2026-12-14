package app.notekea.chat.domain.loop

import app.notekea.chat.domain.agent.AgentStep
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

/** A turn that offers the web names what it would search for, as [app.notekea.chat.domain.loop.web.WebQuery] says. */
class WebOfferQueryTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(contentStore = store)
    private val arepas = RelativePath(value = "Recipes/Arepas.md")

    private val turn = loopTurn(
        engine = engine,
        cache = cache,
        toolsets = Toolsets(
            byKind = mapOf(WorkKind.ASK to listOf(ReadTool(noteTextCache = cache), AnswerTool()))
        )
    )

    @Test
    fun `an answer the notes lack offers the web for what the request asks`() = runTest {
        store.texts[arepas] = "Mix the flour with water."
        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"ask","skill":"none"}"""
                asked.startsWith(prefix = "You say what a request") -> """{"query":"ranas"}"""
                asked.startsWith(prefix = CALLS) && calls++ == 0 -> """{"tool":"read","note":"Arepas"}"""
                asked.startsWith(prefix = CALLS) -> """{"tool":"answer","text":"Not there."}"""
                asked.startsWith(prefix = "Write the answer") -> "The notes do not say what frogs eat."
                else -> ""
            }
        }

        val steps = turn(
            task = "investiga qué comen las ranas",
            vaultPath = VAULT,
            notes = listOf(entry(path = arepas.value)),
            context = ActionContext(today = "2026-12-14", notes = listOf("Recipes/Arepas")),
            openNote = null
        ).toList()

        val last = steps.last() as AgentStep.Finished
        assertEquals(expected = true to "ranas", actual = last.isWebOffered to last.webTopic)
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
    }
}
