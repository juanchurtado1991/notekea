package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameReason
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.turn.loopTurn
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class DraftedConclusionTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val launch = RelativePath("Projects/Launch.md")
    private val trip = RelativePath("Projects/Trip.md")

    @Test
    fun `an answer held, then no readable call, is written with the held draft as its conclusion`() = runTest {
        turnOf("Overdue: the announcement.")

        val isConcluded = engine.generated.any { prompt ->
            prompt.last().text.contains("Your conclusion while working") &&
                prompt.last().text.contains(DRAFT)
        }

        assertEquals(true, isConcluded)
    }

    @Test
    fun `a held draft is never shown as the answer when the writer fails`() = runTest {
        val shown = turnOf(written = "")
            .filterIsInstance<AgentStep.Finished>()
            .map { it.summary }

        val isShown = DRAFT in shown

        assertEquals(false, isShown)
    }

    private suspend fun turnOf(written: String): List<AgentStep> {
        store.texts[launch] = "- [ ] Write the announcement 2026-10-30"
        store.texts[trip] = "- [ ] Book the flights 2026-11-20"

        val calls = ArrayDeque(listOf(READ, ANSWER, BLANK))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of("ask")
                }

                asked.startsWith(LOOP_PROMPT) -> {
                    calls.removeFirstOrNull() ?: "not a call"
                }

                asked.startsWith("Say how much") -> {
                    """{"holds":"all"}"""
                }

                else -> {
                    written
                }
            }
        }

        val frame = TaskFrame(
            listOf(FrameTarget(launch)),
            FrameCount.ONE,
            listOf(launch, trip),
            "the launch",
            reason = FrameReason.NAMES
        )

        return loopTurn(
            engine = engine,
            cache = cache,
            toolsets = Toolsets(mapOf(WorkKind.ASK to listOf(ReadTool(cache), AnswerTool()))),
            frames = FrameSource { _, _, _, _, _, _, _, _ -> frame }
        )(
            TurnTask("what is pending for the launch?"),
            VAULT,
            listOf(launch, trip).map { entry(it.value) },
            ActionContext("2026-12-12", notes = listOf(launch, trip).map { it.bare() }),
            null
        ).toList()
    }

    private companion object {
        const val DRAFT = "Write the announcement 2026-10-30 is overdue."
        const val READ = """{"tool":"read","note":"Projects/Trip"}"""
        const val ANSWER = """{"tool":"answer","text":"$DRAFT"}"""
        const val BLANK = """{"tool":"answer","text":""}"""
    }
}
