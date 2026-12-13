package app.notekea.chat.domain.loop.end

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameReason
import app.notekea.chat.domain.loop.frame.FrameSource
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.loopTurn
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
 * A turn that ends on what it has, its answer held, writes the answer with its last draft as the conclusion (batch
 * 14, 2026-12-12: the two overdue tasks the held drafts named were answered as none).
 */
class DraftedConclusionTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(contentStore = store)

    private val launch = RelativePath(value = "Projects/Launch.md")
    private val trip = RelativePath(value = "Projects/Trip.md")

    @Test
    fun `an answer held, then no readable call, is written with the held draft as its conclusion`() =
        runTest {
            turnOf(written = "Overdue: the announcement.")

            val isConcluded = engine.generated.any { prompt ->
                prompt.last().text.contains(other = "Your conclusion while working") &&
                    prompt.last().text.contains(other = DRAFT)
            }

            assertEquals(expected = true, actual = isConcluded)
        }

    @Test
    fun `a held draft is never shown as the answer when the writer fails`() = runTest {
        val shown = turnOf(written = "")
            .filterIsInstance<AgentStep.Finished>()
            .map { it.summary }

        val isShown = DRAFT in shown

        assertEquals(expected = false, actual = isShown)
    }

    // Read the trip, answer (held: the launch is the note meant, unread), answer blank, then nothing readable; the
    // answer's writer replies [written].
    private suspend fun turnOf(written: String): List<AgentStep> {
        store.texts[launch] = "- [ ] Write the announcement 2026-10-30"
        store.texts[trip] = "- [ ] Book the flights 2026-11-20"

        val calls = ArrayDeque(elements = listOf(READ, ANSWER, BLANK))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> {
                    """{"work":"ask","skill":"none"}"""
                }

                asked.startsWith(prefix = CALLS) -> {
                    calls.removeFirstOrNull() ?: "not a call"
                }

                asked.startsWith(prefix = "Say whether") -> {
                    """{"answers": true}"""
                }

                else -> {
                    written
                }
            }
        }

        val frame = TaskFrame(
            targets = listOf(FrameTarget(note = launch)),
            count = FrameCount.ONE,
            candidates = listOf(launch, trip),
            words = "the launch",
            reason = FrameReason.WORDS
        )

        return loopTurn(
            engine = engine,
            cache = cache,
            toolsets = Toolsets(
                byKind = mapOf(
                    WorkKind.ASK to listOf(ReadTool(noteTextCache = cache), AnswerTool())
                )
            ),
            frames = FrameSource { _, _, _, _, _, _, _ -> frame }
        )(
            task = "what is pending for the launch?",
            vaultPath = VAULT,
            notes = listOf(launch, trip).map { entry(path = it.value) },
            context = ActionContext(
                today = "2026-12-12",
                notes = listOf(launch, trip).map { it.bare() }
            ),
            openNote = null
        ).toList()
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val DRAFT = "Write the announcement 2026-10-30 is overdue."
        const val READ = """{"tool":"read","note":"Projects/Trip"}"""
        const val ANSWER = """{"tool":"answer","text":"$DRAFT"}"""
        const val BLANK = """{"tool":"answer","text":""}"""
    }
}
