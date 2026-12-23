package app.notekea.shell.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.viewModelScope
import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.conversation.ProposalOutcome
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.presentation.chatViewModel
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.presentation.platform.LocalWindowCloseGuard
import app.notekea.core.presentation.platform.WindowCloseGuard
import app.notekea.shell.presentation.follow.FollowChatChanges
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A plan being made when the window closes ends first, and the chat's history says it was done. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class ChatChangesBeforeCloseScreenTest {
    private val guard = WindowCloseGuard()
    private val engine = FakeLlmEngine()
    private val runner = FakeActionRunner()
    private val history = FakeChatHistoryStore()
    private var calls = 0

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("write")
                asked.startsWith(LOOP_PROMPT) -> if (calls++ == 0) CREATE else PROPOSE
                else -> "A short note."
            }
        }
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the window waits for the plan under way and its history`() = runComposeUiTest {
        val chat = chatViewModel(engine, runner = runner, history = history)

        setContent {
            CompositionLocalProvider(LocalWindowCloseGuard provides guard) { FollowChatChanges(chat) }
        }

        chat.onIntent(ChatIntent.OnNotesChange(emptyList()))
        chat.onIntent(ChatIntent.OnIndexChange(true))
        chat.onIntent(ChatIntent.OnQuestionChange("create a note Groceries"))
        chat.onIntent(ChatIntent.OnSend)

        waitUntil(timeoutMillis = TIMEOUT) {
            chat.state.value.entries
                .lastOrNull()
                ?.proposed != null
        }

        runner.gate.close()

        val asked = chat.state.value.entries
            .last()
        chat.onIntent(ChatIntent.OnActionConfirm(asked.id))

        val closing = CoroutineScope(Dispatchers.Main).async { guard.beforeClose() }
        waitForIdle()
        val isClosedEarly = closing.isCompleted
        runner.gate.open()
        waitUntil(timeoutMillis = TIMEOUT) { closing.isCompleted }
        chat.viewModelScope.cancel()

        assertEquals(
            false to ProposalOutcome.DONE,
            isClosedEarly to history.turns.values
                .single()
                .last()
                .proposal
                ?.outcome
        )
    }

    private companion object {
        const val TIMEOUT = 5_000L
        const val CREATE = """{"tool":"create_note","title":"Groceries"}"""
        const val PROPOSE = """{"tool":"propose","summary":"A note Groceries."}"""
    }
}
