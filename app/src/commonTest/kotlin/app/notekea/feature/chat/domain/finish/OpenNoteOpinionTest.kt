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

class OpenNoteOpinionTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val speech = RelativePath("Family/Speech.md")

    @Test
    fun `a conclusion the open note backs is kept, one it does not back or of a note guessed is not`() = runTest {
        assertEquals(
            listOf(BACKED, "", "", BACKED),
            listOf(
                answerOf(BACKED, openNote = speech),
                answerOf(INVENTED, openNote = speech),
                answerOf(BACKED, openNote = null),
                answerOf(BACKED, openNote = null, isGuessed = false)
            )
        )
    }

    private suspend fun answerOf(draft: String, openNote: RelativePath?, isGuessed: Boolean = true): String {
        store.texts[speech] = "Dear guests, Odile and Bernd met in the rain."
        val calls = ArrayDeque(listOf("""{"tool":"read","note":"Family/Speech"}"""))
        val name = if (draft == INVENTED) "Bernardo" else "Odile"

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: """{"tool":"answer","text":"$draft"}"""
                asked.startsWith("Say how much") -> """{"holds":"nothing"}"""
                asked.startsWith("You are given what") -> """{"told":"no"}"""
                asked.startsWith("You list the names") -> """{"names":["$name"],"aside":[]}"""
                else -> "NOT_FOUND"
            }
        }

        val frame = TaskFrame(
            listOf(FrameTarget(speech, isGuessed = isGuessed)),
            FrameCount.ONE,
            listOf(speech),
            "this speech"
        )

        val steps = loopTurn(
            engine,
            cache,
            Toolsets(mapOf(WorkKind.ASK to listOf(ReadTool(cache), AnswerTool()))),
            FrameSource { _, _, _, _, _, _, _, _ -> frame }
        )(
            TurnTask("wie findest du diese Rede?"),
            VAULT,
            listOf(entry(speech.value)),
            ActionContext("2026-12-28", notes = listOf(speech.bare())),
            openNote
        ).toList()

        return (steps.last() as AgentStep.Finished).summary
    }

    private companion object {
        const val BACKED = "Der Anfang mit Odile im Regen ist warm."
        const val INVENTED = "Der Anfang mit Bernardo im Regen ist warm."
    }
}
