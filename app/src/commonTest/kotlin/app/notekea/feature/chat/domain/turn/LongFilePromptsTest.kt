package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.llm.domain.LongText
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.context.AttachedFile
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.understand.TurnRouter
import app.notekea.feature.chat.domain.understand.WorkKind
import app.notekea.feature.chat.domain.writing.ComposeNotesUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

class LongFilePromptsTest {
    private val engine = FakeLlmEngine().apply { isBounded = true }
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val lease = RelativePath("Lease.md")
    private val notes = listOf(entry(lease.value))
    private val composer = ComposeNotesUseCase(engine, cache, GhostTextNotesReader(), GhostModelJson())

    private fun contextOf(tokens: Int) {
        engine.readiness = Outcome.Success(LlmModelInfo(contextTokens = tokens))
    }

    private suspend fun bodyOf(task: TurnTask): String? = withContext(LongText.of(task.file)) {
        composer(
            ActionStep(ActionKind.WRITE_FROM_NOTES, listOf(lease), title = "Compared", text = "compare them"),
            task,
            VAULT,
            notes
        ).valueOrNull()?.content?.single()?.text
    }

    @Test
    fun `a note is written from a file and the notes, whole or digested`() = runTest {
        contextOf(CPU_CONTEXT)
        engine.reply = { BODY }

        val read = listOf(NOTE_CHARS, NOTE_CHARS * 4).map { chars ->
            store.texts[lease] = "rent ".repeat(chars / 5)
            cache.close(VAULT)
            bodyOf(TASK)
        }

        assertEquals(List(2) { "# Compared\n\n$BODY\n" }, read)
    }

    @Test
    fun `notes that alone fill the prompt leave the file room in it`() = runTest {
        contextOf(CPU_CONTEXT)
        engine.reply = { BODY }
        store.texts[lease] = "rent ".repeat(NOTE_CHARS * 11 / 5 / 5)
        bodyOf(TASK)
        val held = engine.generated.minOf {
            it
                .last()
                .text
                .split("palabra")
                .size - 1
        }
        assertEquals(true, held > CPU_CONTEXT / 20)
    }

    @Test
    fun `a file that fits beside the notes reaches the writer as it is`() = runTest {
        contextOf(CPU_CONTEXT * 2)
        engine.reply = { BODY }
        store.texts[lease] = "rent ".repeat(NOTE_CHARS / 5)
        bodyOf(TASK)
        assertEquals(true, engine.generated.all { TASK.text in it.last().text })
    }

    @Test
    fun `every call of a turn that reads a long note holds in the context`() = runTest {
        contextOf(LlmModelInfo.DEFAULT_CONTEXT_TOKENS)
        store.texts[lease] = "rent ".repeat(NOTE_CHARS / 5)

        engine.scriptTurn(
            """{"tool":"read","note":"Lease"}""",
            """{"tool":"answer","text":"It is paid every month."}""",
            """{"tool":"answer","text":"It is paid every month."}"""
        )

        val tools = Toolsets(mapOf(WorkKind.ASK to listOf(ReadTool(cache), AnswerTool())))
        val context = ActionContext("2026-12-22", notes = listOf("Lease"))
        val steps = loopTurn(engine, cache, tools)(TASK, VAULT, notes, context, null).toList()

        val longest = engine.generated.zip(engine.options).maxOf { (messages, options) ->
            messages.sumOf { engine.tokensOf(it.text) } + options.maxTokens
        }

        // The final answer's 11,400 is in no text read, so the conclusion is what is said.
        assertEquals(
            listOf(AgentStep.Finished("It is paid every month."), true),
            listOf(steps.last(), longest <= LlmModelInfo.DEFAULT_CONTEXT_TOKENS)
        )
    }

    @Test
    fun `a message after a request with a file goes on with it, or takes its offer of the web`() = runTest {
        contextOf(LlmModelInfo.DEFAULT_CONTEXT_TOKENS)
        engine.reply = { """{"follows":"yes","searches":"yes"}""" }
        val router = TurnRouter(engine, GhostModelJson())

        assertEquals(
            listOf<Any>(TASK.goingOn("créala"), true),
            listOf(router.requestOf(TurnTask("créala"), TASK), router.isSearchTaken("dale", TASK))
        )
    }

    private companion object {
        const val CPU_CONTEXT = 8_192
        const val NOTE_CHARS = 12_000
        const val BODY = "The file says more than the note about what is paid every month, and to whom."
        val TASK = TurnTask("Compare it with my lease", "palabra ".repeat(AttachedFile.MOST_CHARS / 8))
    }
}
