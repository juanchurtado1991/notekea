package app.notekea.chat.domain.loop

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.lookup.SearchTool
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The web offered under what the notes lack names the topic, not the request: "Search the web for 'ranas'", never
 * for "busca en mis notas qué comen las ranas" (the developer, 2026-12-14, for every request, not one).
 */
class WebTopicTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(contentStore = store)
    private val arepas = RelativePath(value = "Recipes/Arepas.md")

    @Test
    fun `the web offer names what the notes were searched for`() = runTest {
        store.texts[arepas] = "Mix the flour with water."
        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"ask","skill":"none"}"""
                asked.startsWith(prefix = PERSON_ASKED) -> """{"person":"no"}"""
                asked.startsWith(prefix = CALLS) && calls++ == 0 -> """{"tool":"search","query":"ranas"}"""
                asked.startsWith(prefix = CALLS) -> """{"tool":"answer","text":"Not there."}"""
                asked.startsWith(prefix = "Write the answer") -> "The notes do not say what frogs eat."
                else -> ""
            }
        }

        val steps = turn()(
            task = "busca en mis notas qué comen las ranas",
            vaultPath = VAULT,
            notes = listOf(entry(path = arepas.value)),
            context = ActionContext(today = "2026-12-14", notes = listOf("Recipes/Arepas")),
            openNote = null
        ).toList()

        val last = steps.last() as AgentStep.Finished

        assertEquals(expected = true to "ranas", actual = last.isWebOffered to last.webTopic)
    }

    private fun turn() = loopTurn(
        engine = engine,
        cache = cache,
        toolsets = Toolsets(
            byKind = mapOf(
                WorkKind.ASK to listOf(
                    SearchTool(
                        passageSearch = PassageSearch(
                            textEmbedder = FakeTextEmbedder(),
                            vectorIndex = FakeVectorIndex(),
                            noteTextCache = cache,
                            llmEngine = engine
                        ),
                        noteTextCache = cache
                    ),
                    ReadTool(noteTextCache = cache),
                    AnswerTool()
                )
            )
        )
    )

    private companion object {
        const val PERSON_ASKED = "You say whether a request asks to find out about a private"
        const val CALLS = "You work on a task in the person's notes"
    }
}
