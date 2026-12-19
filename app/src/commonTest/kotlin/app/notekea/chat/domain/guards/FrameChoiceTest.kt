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
import app.notekea.chat.domain.turn.loopTurn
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
import kotlin.test.assertEquals

/**
 * A change to another note than the one the frame says the task means, or an answer with it unread
 * (`docs/agent-frame.md`): held once when the words settled the frame, never when it is the model's guess.
 */
class FrameChoiceTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(contentStore = store)

    private val vendor = RelativePath(value = "Meetings/Vendor call.md")
    private val review = RelativePath(value = "Meetings/Design review.md")

    private suspend fun isHeld(isGuessed: Boolean, call: String = TAG): Boolean {
        val calls = ArrayDeque(elements = listOf(READ, call, PROPOSE))
        val before = engine.generated.size

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"organize","skill":"none"}"""
                asked.startsWith(prefix = CALLS) -> calls.removeFirstOrNull() ?: PROPOSE
                else -> "Done."
            }
        }

        val frame = TaskFrame(
            targets = listOf(FrameTarget(note = vendor, isGuessed = isGuessed)),
            count = FrameCount.ONE,
            candidates = listOf(vendor, review),
            words = "my call w marta",
            reason = if (isGuessed) FrameReason.PICK else FrameReason.WORDS
        )

        loopTurn(
            engine = engine,
            cache = cache,
            toolsets = Toolsets(
                byKind = mapOf(
                    WorkKind.ORGANIZE to listOf(
                        ReadTool(noteTextCache = cache),
                        ChangeTools.addTag,
                        AnswerTool(),
                        ProposeTool()
                    )
                )
            ),
            frames = FrameSource { _, _, _, _, _, _, _ -> frame }
        )(
            task = "tag my call w marta as a meeting",
            vaultPath = VAULT,
            notes = listOf(vendor, review).map { entry(path = it.value) },
            context = ActionContext(
                today = "2026-12-12",
                notes = listOf(vendor, review).map { it.bare() }
            ),
            openNote = null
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
    fun `a change or answer from another note is held when the words settled the frame, never on a guess`() =
        runTest {
            store.texts[vendor] = "Quartz counters, six weeks."
            store.texts[review] = "Ana and Marta: the right panel becomes an inspector."

            val held = listOf(TAG, ANSWER).flatMap { call ->
                listOf(false, true).map { isGuessed -> isHeld(isGuessed = isGuessed, call = call) }
            }

            assertEquals(
                expected = listOf(true, false, true, false),
                actual = held
            )
        }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val PROPOSE = """{"tool":"propose","summary":"Done."}"""
        const val TAG = """{"tool":"add_tag","notes":["Meetings/Design review"],"tag":"meeting"}"""
        const val READ = """{"tool":"read","note":"Meetings/Design review"}"""
        const val ANSWER = """{"tool":"answer","text":"Marta reviewed the inspector."}"""
        val HELD = listOf("(Not added: the task means", "(Not done: the task means")
    }
}
