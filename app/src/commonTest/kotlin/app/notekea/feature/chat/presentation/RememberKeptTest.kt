package app.notekea.feature.chat.presentation

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.FakeActionRunner
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.ChatIntent
import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.platformLogWriter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class RememberKeptTest : ViewModelTestBase() {
    private val runner = FakeActionRunner()

    private fun TestScope.statusOf(
        work: String,
        change: String,
        request: String,
        memory: String = ""
    ): ActionStatus? {
        var calls = 0
        val engine = FakeLlmEngine()
        engine.scoreOf = { _, _ -> 1f }

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of(work)
                }

                asked.startsWith(LOOP_PROMPT) -> {
                    if (calls++ == 0) change else PROPOSE
                }

                asked == WordsQuestions.UNKEPT.system -> {
                    """{"private":"","guess":""}"""
                }

                else -> {
                    "A short note."
                }
            }
        }

        val store = FakeNoteContentStore()
        store.texts[MemoryNote.PATH] = memory

        val viewModel = ready(chatViewModel(engine, store, runner = runner), listOf(entry(MemoryNote.PATH.value)))

        ask(viewModel, request)

        replies += viewModel.state.value.entries
            .last()
            .answer

        leftOut += viewModel.state.value.entries
            .last()
            .action
            ?.leftOut
            .orEmpty()

        return viewModel.state.value.entries
            .last()
            .action
            ?.status
    }

    private val replies = mutableListOf<String>()
    private val leftOut = mutableListOf<ActionProblem>()

    @Test
    fun `a line to remember is kept at once, and a new note still waits for Do it`() = runTest(testDispatcher) {
        val remembered = statusOf(
            "organize",
            REMEMBER,
            "remember that my dentist is Dr. Ruiz"
        )

        val created = statusOf(
            "write",
            CREATE,
            "create a note Groceries"
        )

        assertEquals(
            listOf<Any?>(
                ActionStatus.DONE,
                ActionStatus.PROPOSED,
                1,
                "I'll remember that: my dentist is Dr. Ruiz. (en)"
            ),
            listOf(remembered, created, runner.ran.size, replies.first())
        )
    }

    @Test
    fun `a line with a number as long as an account's waits for Do it`() = runTest(testDispatcher) {
        val lines = listOf(
            "my account is 12345678901234",
            "my account is 1234 5678 9012",
            "my card is 4111 1111 1111 1111 123",
            "my card is 4111 1111 1111 1111 12/27",
            "my account is ES91 2100 0418 4502 0005 1332 BBVA"
        )

        val ended = lines.map { statusOf("organize", ACCOUNT.replace(LINE, it), "remember that $it") }
        assertEquals(List(lines.size) { ActionStatus.PROPOSED } to 0, ended to runner.ran.size)
    }

    // Lower-case words after a code have the shape of an IBAN.
    @Test
    fun `a line with a code before its words is kept at once`() = runTest(testDispatcher) {
        val lines = listOf("CS50 homework goes in Study", "KW12 meetings go in Work")
        val ended = lines.map { statusOf("organize", ACCOUNT.replace(LINE, it), "remember that $it") }
        assertEquals(List(lines.size) { ActionStatus.DONE } to lines.size, ended to runner.ran.size)
    }

    @Test
    fun `the card says when the memory is longer than a turn is given`() = runTest(testDispatcher) {
        val long = List(40) { "- The notes of the team number $it go in the folder of the year they were written in" }

        listOf("- I like tea", long.joinToString("\n")).forEach {
            statusOf("organize", REMEMBER, "remember that my dentist is Dr. Ruiz", it)
        }

        assertEquals(
            listOf(
                "I'll remember that: my dentist is Dr. Ruiz. (en)",
                "I'll remember that: my dentist is Dr. Ruiz. (en) Memory full (en)"
            ) to listOf<ActionProblem>(ActionProblem.MemoryFull),
            replies to leftOut
        )
    }

    @Test
    fun `a line that could not be kept is logged`() = runTest(testDispatcher) {
        val logged = mutableListOf<String>()

        Logger.setLogWriters(
            object : LogWriter() {
                override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
                    logged += message
                }
            }
        )

        try {
            runner.refusal = ActionProblem.NotWritten("Memory")
            val viewModel = ready(chatViewModel(FakeLlmEngine(), runner = runner), emptyList())
            send(viewModel, ChatIntent.OnRemember("Laura is Laura Castro"))
        } finally {
            Logger.setLogWriters(platformLogWriter())
        }

        assertEquals(1, logged.count { "The chat's memory was not changed" in it })
    }

    @Test
    fun `a line that could not be kept is said until the next one is`() = runTest(testDispatcher) {
        val viewModel = ready(chatViewModel(FakeLlmEngine(), runner = runner), emptyList())
        val said = mutableListOf<Boolean>()

        fun remember() {
            send(viewModel, ChatIntent.OnRemember("Laura is Laura Castro"))
            said += viewModel.state.value.isMemoryUnwritten
        }

        runner.refusal = ActionProblem.NotWritten("Memory")
        remember()
        runner.refusal = null
        remember()
        runner.broken = IllegalStateException("the disk is gone")
        remember()

        assertEquals(listOf(true, false, true), said)
    }

    @Test
    fun `that a line was not kept goes with any later request, and with the chat`() = runTest(testDispatcher) {
        runner.refusal = ActionProblem.NotWritten("Memory")

        val after = listOf(ChatIntent.OnRequest("summarize my week"), ChatIntent.OnClearHistory).map { next ->
            val viewModel = ready(chatViewModel(FakeLlmEngine(), runner = runner), emptyList())
            send(viewModel, ChatIntent.OnRemember("Laura is Laura Castro"))
            val isSaid = viewModel.state.value.isMemoryUnwritten
            send(viewModel, next)
            isSaid to viewModel.state.value.isMemoryUnwritten
        }

        assertEquals(List(size = 2) { true to false }, after)
    }

    private companion object {
        const val REMEMBER = """{"tool":"remember","line":"my dentist is Dr. Ruiz","section":"people"}"""
        const val LINE = "the line"
        const val ACCOUNT = """{"tool":"remember","line":"$LINE","section":"about"}"""
        const val CREATE = """{"tool":"create_note","title":"Groceries"}"""
        const val PROPOSE = """{"tool":"propose","summary":"Done."}"""
    }
}
