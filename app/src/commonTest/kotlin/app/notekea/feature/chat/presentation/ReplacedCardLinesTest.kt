package app.notekea.feature.chat.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.work.HandTool
import app.notekea.feature.chat.domain.tools.app.ShowTools
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.MemoryTool
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.domain.turn.RunTurnUseCase
import app.notekea.feature.chat.domain.understand.WorkKind
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ReplacedCardLinesTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val calls = ArrayDeque<String>()

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.ORGANIZE to listOf(
                ChangeTools.addTag,
                ChangeTools.append,
                MemoryTool.remember,
                ProposeTool(),
                ShowTools.of { false }.first(),
                HandTool.help
            )
        )
    )

    private fun TestScope.started(vararg script: String): ChatViewModel {
        calls += script
        engine.scoreOf = { _, _ -> 1f }

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(FOLLOW_ASKED) -> """{"follows":"yes"}"""
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: PROPOSE
                asked == WordsQuestions.UNKEPT.system -> """{"private":"","guess":""}"""
                else -> ""
            }
        }

        val store = FakeNoteContentStore().apply { texts[DUNE] = "# Dune\n" }
        return ready(chatViewModel(engine, store, toolsets = toolsets), listOf(entry(DUNE.value)))
    }

    private fun linesOf(viewModel: ChatViewModel): Pair<ActionStatus?, List<String?>> {
        val action = viewModel.state.value.entries
            .last()
            .action

        return action?.status to action
            ?.leftOut
            .orEmpty()
            .filterIsInstance<ActionProblem.NotCarried>()
            .map { it.step.tag ?: it.step.text }
    }

    @Test
    fun `whatever ends the turn, its card says what the one it replaces had`() = runTest(testDispatcher) {
        val manyTags = List(RunTurnUseCase.MAX_STEPS - 1) { tag("shelf$it") }

        val ends = listOf(
            listOf(tag("later"), """{"tool":"open_note","note":"Dune"}"""),
            listOf(tag("later"), """{"tool":"help"}"""),
            manyTags,
            listOf(tag("later"), PROPOSE, PROPOSE)
        ).map { end ->
            calls.clear()
            val viewModel = started(tag("scifi"), PROPOSE, *end.toTypedArray())
            ask(viewModel, "tag Dune with scifi")
            ask(viewModel, "and with ${manyTags.indices.joinToString { "shelf$it" }}, later, and open it")
            linesOf(viewModel)
        }

        assertEquals(List(ends.size) { ActionStatus.PROPOSED to listOf<String?>("scifi") }, ends)
    }

    @Test
    fun `text corrected leaves the old one said, and what the card still holds is not`() = runTest(testDispatcher) {
        val viewModel = started(append("milk"), tag("scifi"), PROPOSE, append("whole milk"), tag("scifi"), PROPOSE)
        ask(viewModel, "add milk to Dune and tag it scifi")
        ask(viewModel, "better whole milk")

        assertEquals(ActionStatus.PROPOSED to listOf<String?>("milk"), linesOf(viewModel))
    }

    @Test
    fun `a step the person unticked is not said`() = runTest(testDispatcher) {
        val viewModel = started(tag("scifi"), tag("old"), PROPOSE, tag("later"), PROPOSE, PROPOSE)
        val waiting = ask(viewModel, "tag Dune with scifi and old")
        send(viewModel, ChatIntent.OnActionStepToggle(waiting.id, 1))
        ask(viewModel, "and with later")

        assertEquals(ActionStatus.PROPOSED to listOf<String?>("scifi"), linesOf(viewModel))
    }

    @Test
    fun `a card done or cancelled before the new one was not waiting, so nothing of it is said`() =
        runTest(testDispatcher) {
            val said = listOf(ChatIntent::OnActionConfirm, ChatIntent::OnActionCancel).map { answered ->
                calls.clear()
                val viewModel = started(tag("scifi"), PROPOSE, tag("later"), PROPOSE)
                val first = ask(viewModel, "tag Dune with scifi")
                send(viewModel, answered(first.id))
                ask(viewModel, "and with later")
                linesOf(viewModel)
            }

            assertEquals(List(2) { ActionStatus.PROPOSED to emptyList<String?>() }, said)
        }

    @Test
    fun `a line remembered at once leaves the card waiting, so nothing of it is said to be gone`() =
        runTest(testDispatcher) {
            val remember = """{"tool":"remember","line":"my dentist is Dr. Ruiz","section":"people"}"""
            val viewModel = started(tag("scifi"), PROPOSE, remember, PROPOSE, PROPOSE)
            ask(viewModel, "tag Dune with scifi")
            ask(viewModel, "remember that my dentist is Dr. Ruiz")

            val first = viewModel.state.value.entries
                .first()
                .action
                ?.status

            assertEquals(
                ActionStatus.PROPOSED to (ActionStatus.DONE to emptyList<String?>()),
                first to linesOf(viewModel)
            )
        }

    @Test
    fun `a line is the one asked before, with the mark the app gives it to go on a list or without`() =
        runTest(testDispatcher) {
            val list = listOf(append("- bread"), append("- eggs"))

            val said = listOf(
                listOf(append("milk"), PROPOSE) + list + listOf(append("milk"), PROPOSE),
                list + listOf(append("milk"), PROPOSE, append("- milk"), PROPOSE, PROPOSE)
            ).map { script ->
                calls.clear()
                val viewModel = started(*script.toTypedArray())
                ask(viewModel, "add bread, eggs and milk to Dune")
                ask(viewModel, "add bread, eggs and milk to Dune, each on its line")
                linesOf(viewModel)
            }

            assertEquals(
                listOf(emptyList<String?>(), listOf("- bread", "- eggs")).map { ActionStatus.PROPOSED to it },
                said
            )
        }

    private fun tag(name: String) = """{"tool":"add_tag","notes":["Dune"],"tag":"$name"}"""

    private fun append(text: String) = """{"tool":"append","note":"Dune","text":"$text"}"""

    private companion object {
        val DUNE = RelativePath("Dune.md")
        const val FOLLOW_ASKED = "You say whether a person's message"
        const val PROPOSE = """{"tool":"propose","summary":"The changes."}"""
    }
}
