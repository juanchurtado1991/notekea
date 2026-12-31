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
import app.notekea.feature.chat.domain.prompt.AnswerPrompt
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class ReadInPartTurnTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val runTurn = loopTurn(
        engine,
        cache,
        Toolsets(mapOf(WorkKind.ASK to listOf(ReadTool(cache), AnswerTool())))
    )

    private suspend fun toldAfter(answer: String, vararg read: String): List<String> {
        store.texts[RelativePath("Lease.md")] = LONG
        store.texts[RelativePath("Garden.md")] = LONG
        store.texts[RelativePath("Tacos.md")] = "Corn, beans and lime."

        val calls = read.map { """{"tool":"read","note":"$it"}""" } + """{"tool":"answer","text":"$answer"}"""
        val left = ArrayDeque(calls)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                ReadingReply.ASKED in asked -> ReadingReply.of()
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) -> left.removeFirstOrNull() ?: calls.last()
                else -> answer
            }
        }

        val end = runTurn(
            TurnTask("who pays for the water?"),
            VAULT,
            store.texts.keys.map { entry(it.value) },
            ActionContext("2026-12-31", notes = listOf("Lease", "Garden", "Tacos")),
            null
        ).toList()
            .last()

        return (end as AgentStep.Finished).readInPart
    }

    @Test
    fun `an answer from a long note of which only the start was read names it`() = runTest {
        assertEquals(listOf("Lease"), toldAfter("The owner pays (Lease).", "Lease"))
    }

    @Test
    fun `a long note opened in passing is not named, nor a short one the answer is from`() = runTest {
        assertEquals(emptyList(), toldAfter("They need lime (Tacos).", "Lease", "Tacos"))
        assertEquals(listOf("Garden"), toldAfter("The owner pays (Garden).", "Lease", "Garden"))
    }

    @Test
    fun `an answer that the notes do not say it rests on every note read in part`() = runTest {
        assertEquals(listOf("Lease", "Garden"), toldAfter(AnswerPrompt.NOT_FOUND, "Lease", "Tacos", "Garden"))
    }

    private companion object {
        val LONG = "A fact about the house.\n\n".repeat(200)
    }
}
