package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * "ok save that" typed under an answer does what Save as note does, the answer kept word for word (the developer,
 * 2026-12-10): the held-out suite's 12 answered its overview again.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TypedSaveTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val runner = FakeActionRunner()
    private val arepas = RelativePath(value = "Recipes/Arepas.md")

    @Test
    fun `a message asking to keep the answer works on the answer, any other on itself`() =
        runTest(testDispatcher) {
            val tasks = listOf("yes", "no").map { said ->
                secondTaskOf(message = "ok save that", save = said)
            }

            val kept = "ok save that${PastedText.KEPT}$ANSWER"

            assertEquals(
                expected = listOf(true, false),
                actual = tasks.map { it.startsWith(prefix = kept) }
            )
        }

    private fun TestScope.secondTaskOf(message: String, save: String): String {
        store.texts[arepas] = "Mix 2½ cups of warm water with the flour."
        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"ask","skill":"none"}"""

                asked.startsWith(prefix = SAVE_ASKED) ->
                    """{"save":"$save"}"""

                asked.startsWith(prefix = CALLS) && calls++ == 0 -> """{"tool":"read","note":"Arepas"}"""

                asked.startsWith(prefix = CALLS) -> """{"tool":"answer","text":"Arepas."}"""

                asked.startsWith(prefix = "Write the answer") -> ANSWER

                else -> ""
            }
        }

        val viewModel = chatViewModel(
            engine = engine,
            store = store,
            index = FakeVectorIndex(),
            embedder = FakeTextEmbedder(),
            runner = runner,
            history = FakeChatHistoryStore(),
            clipboard = FakeTextClipboard(),
            toolsets = Toolsets(
                byKind = mapOf(
                    WorkKind.ASK to listOf(
                        ReadTool(noteTextCache = NoteTextCache(contentStore = store)),
                        AnswerTool()
                    )
                )
            )
        )

        val notes = listOf(entry(path = arepas.value))
        viewModel.onIntent(intent = ChatIntent.OnNotesChange(notes = notes))
        viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
        advanceUntilIdle()

        listOf("how much water do the arepas take?", message).forEach {
            viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = it))
            viewModel.onIntent(intent = ChatIntent.OnSend)
            advanceUntilIdle()
        }

        return viewModel.state.value.entries.last().task
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val SAVE_ASKED = "You say whether a message to a notes app asks to keep"
        const val ANSWER = "The Arepas note says 2½ cups of warm water."
    }
}
