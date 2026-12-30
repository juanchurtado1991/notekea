package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.index.FakeVectorIndex
import app.notekea.core.notes.domain.index.putBody
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.answer.PassageSearch
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.lookup.SearchTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class UnreadConclusionTurnTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val readings = RelativePath("Health/Glucose.md")
    private val suppliers = RelativePath("Studio/Suppliers.md")
    private val embedder = FakeTextEmbedder()
    private val index = FakeVectorIndex()

    @Test
    fun `an answer given with no note read makes the loop read the note the search showed`() = runTest {
        val body = "# Glucose\n\n## November\n- 11-02: 128\n- 11-05: 131\n- 11-09: 129"
        store.texts[readings] = body
        indexed(body)

        val steps = stepsOf(
            "what is the average of my glucose readings in november?",
            listOf(
                """{"tool":"search","query":"glucose november"}""",
                ANSWER,
                ANSWER
            )
        )

        assertEquals(
            listOf<Any?>(listOf("search", "read"), true),
            listOf(movesOf(steps), steps.last() is AgentStep.Finished)
        )
    }

    @Test
    fun `an answer naming a note not read makes the loop read that note first`() = runTest {
        store.texts[readings] = "# Glucose"
        store.texts[suppliers] = "# Suppliers\n\n- BL-204 — $1,350 — pending"

        val steps = stepsOf(
            "how much is pending with suppliers?",
            listOf(
                """{"tool":"read","note":"Glucose"}""",
                """{"tool":"answer","text":"Suppliers has 1,350 pending."}""",
                ANSWER
            )
        )

        assertEquals(
            listOf<Any?>(listOf("read", "read"), true),
            listOf(movesOf(steps), steps.last() is AgentStep.Finished)
        )
    }

    @Test
    fun `an answer naming a note only as a note read links it is not held for that note`() = runTest {
        store.texts[readings] = "# Glucose"
        store.texts[suppliers] = "# Suppliers\n\n- BL-204 — $1,350 — pending, for [[Glucose]]"

        val steps = stepsOf(
            "how much is pending with suppliers?",
            listOf(
                """{"tool":"read","note":"Suppliers"}""",
                """{"tool":"answer","text":"BL-204, for Glucose: 1,350 pending."}"""
            )
        )

        assertEquals(listOf<Any?>(listOf("read"), true), listOf(movesOf(steps), steps.last() is AgentStep.Finished))
    }

    @Test
    fun `an answer naming a note a note read only links makes the loop read that note first`() = runTest {
        store.texts[readings] = "# Glucose\n\nSee [[Suppliers]]."
        store.texts[suppliers] = "# Suppliers\n\n- BL-204 — $1,350 — pending"

        val steps = stepsOf(
            "how much is pending with suppliers?",
            listOf(
                """{"tool":"read","note":"Glucose"}""",
                """{"tool":"answer","text":"Suppliers has 1,350 pending."}""",
                ANSWER
            )
        )

        assertEquals(
            listOf<Any?>(listOf("read", "read"), true),
            listOf(movesOf(steps), steps.last() is AgentStep.Finished)
        )
    }

    private fun movesOf(steps: List<AgentStep>): List<String> = steps
        .filterIsInstance<AgentStep.Moving>()
        .map { it.move }

    private suspend fun stepsOf(task: String, called: List<String>): List<AgentStep> {
        engine.scoreOf = { _, _ -> 4f }

        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) -> called.getOrElse(calls++) { ANSWER }
                else -> "The average is 129."
            }
        }

        val turn = loopTurn(
            engine,
            cache,
            Toolsets(
                mapOf(
                    WorkKind.ASK to listOf(
                        SearchTool(
                            PassageSearch(
                                embedder,
                                index,
                                cache,
                                engine
                            ),
                            cache
                        ),
                        ReadTool(cache),
                        AnswerTool()
                    )
                )
            )
        )

        return turn(
            TurnTask(task),
            VAULT,
            listOf(entry(readings.value), entry(suppliers.value)),
            ActionContext("2026-11-26", notes = listOf("Health/Glucose", "Studio/Suppliers")),
            null
        ).toList()
    }

    private suspend fun indexed(body: String) = index.putBody(embedder, readings, body)

    private companion object {
        const val ANSWER = """{"tool":"answer","text":"The average is 129."}"""
    }
}
