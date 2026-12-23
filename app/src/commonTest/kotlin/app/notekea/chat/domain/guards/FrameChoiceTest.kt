package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameReason
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.loopTurn
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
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
 * A change to another note than the one the frame says the task means, or an answer with it unread: held once when the
 * words settled the frame, never when it is the model's guess.
 */
class FrameChoiceTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val vendor = RelativePath("Meetings/Vendor call.md")
    private val review = RelativePath("Meetings/Design review.md")

    private suspend fun isHeld(isGuessed: Boolean, call: String = TAG): Boolean {
        val calls = ArrayDeque(listOf(READ, call, PROPOSE))
        val before = engine.generated.size

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: PROPOSE
                else -> "Done."
            }
        }

        val frame = TaskFrame(
            listOf(FrameTarget(vendor, isGuessed = isGuessed)),
            FrameCount.ONE,
            listOf(vendor, review),
            "my call w marta",
            reason = if (isGuessed) FrameReason.PICK else FrameReason.NAMES
        )

        loopTurn(
            engine = engine,
            cache = cache,
            toolsets = Toolsets(
                mapOf(
                    WorkKind.ORGANIZE to listOf(
                        ReadTool(cache),
                        ChangeTools.addTag,
                        ChangeTools.writeNote,
                        AnswerTool(),
                        ProposeTool()
                    )
                )
            ),
            frames = FrameSource { _, _, _, _, _, _, _, _ -> frame }
        )(
            TurnTask("tag my call w marta as a meeting"),
            VAULT,
            listOf(vendor, review).map { entry(it.value) },
            ActionContext(
                "2026-12-12",
                notes = listOf(vendor, review).map { it.bare() }
            ),
            null
        ).toList()

        return engine
            .generated
            .drop(n = before)
            .any { prompt ->
                prompt.any { message ->
                    HELD.any { held ->
                        held in message.text
                    }
                }
            }
    }

    // Held-out 20, batch 12 (2026-12-12): "make a meeting note for my call w marta" was guessed as Vendor call, and
    // the turn's notes from the design review, where Marta is, were held back for the vendor's note.
    @Test
    fun `a change or answer from another note is held when the words settled the frame, never on a guess`() = runTest {
        store.texts[vendor] = "Quartz counters, six weeks."
        store.texts[review] = "Ana and Marta: the right panel becomes an inspector."

        val held = listOf(TAG, ANSWER).flatMap { call ->
            listOf(false, true).map { isGuessed -> isHeld(isGuessed, call) }
        }

        assertEquals(
            listOf(true, false, true, false),
            held
        )
    }

    @Test
    fun `the notes a new one is written from are not notes changed`() = runTest {
        store.texts[vendor] = "Quartz counters, six weeks."
        store.texts[review] = "Ana and Marta: the right panel becomes an inspector."

        assertEquals(false, isHeld(false, WRITE))
    }

    private companion object {
        const val WRITE =
            """{"tool":"write_note","title":"Panel","notes":["Meetings/Design review"],"text":"A summary of it"}"""

        const val PROPOSE = """{"tool":"propose","summary":"Done."}"""
        const val TAG = """{"tool":"add_tag","notes":["Meetings/Design review"],"tag":"meeting"}"""
        const val READ = """{"tool":"read","note":"Meetings/Design review"}"""
        const val ANSWER = """{"tool":"answer","text":"Marta reviewed the inspector."}"""
        val HELD = listOf("(Not added: the task means", "the note the task means, which you had not read")
    }
}
