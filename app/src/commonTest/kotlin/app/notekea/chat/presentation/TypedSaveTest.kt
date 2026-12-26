package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeWordForms
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** "ok save that" typed under an answer does what Save as note does. */
@OptIn(ExperimentalCoroutinesApi::class)
class TypedSaveTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val runner = FakeActionRunner()
    private val arepas = RelativePath("Recipes/Arepas.md")

    @Test
    fun `a message asking to keep the answer works on the answer, any other on itself`() = runTest(testDispatcher) {
        val tasks = listOf("yes", "no").map { said ->
            secondTaskOf("ok save that", said)
        }

        val kept = TurnTask("ok save that", kept = ANSWER).text

        assertEquals(
            listOf(true, false),
            tasks.map { it.startsWith(kept) }
        )
    }

    private fun TestScope.secondTaskOf(message: String, save: String): String {
        store.texts[arepas] = "Mix 2½ cups of warm water with the flour."
        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of("ask")
                }

                asked.startsWith(SAVE_ASKED) -> {
                    """{"save":"$save"}"""
                }

                asked.startsWith(LOOP_PROMPT) && calls++ == 0 -> {
                    """{"tool":"read","note":"Arepas"}"""
                }

                asked.startsWith(LOOP_PROMPT) -> {
                    """{"tool":"answer","text":"Arepas."}"""
                }

                asked.startsWith("Write the answer") -> {
                    ANSWER
                }

                else -> {
                    ""
                }
            }
        }

        val viewModel = chatViewModel(
            engine,
            store,
            runner = runner,
            toolsets = Toolsets(
                mapOf(
                    WorkKind.ASK to listOf(
                        ReadTool(NoteTextCache(store), FakeWordForms()),
                        AnswerTool()
                    )
                )
            )
        )

        val notes = listOf(entry(arepas.value))
        ready(viewModel, notes)

        listOf("how much water do the arepas take?", message).forEach {
            ask(viewModel, it)
        }

        return viewModel.state.value.entries
            .last()
            .task
            .text
    }

    private companion object {
        const val SAVE_ASKED = "You say whether a message to a notes app asks to keep"
        const val ANSWER = "The Arepas note says 2½ cups of warm water."
    }
}
