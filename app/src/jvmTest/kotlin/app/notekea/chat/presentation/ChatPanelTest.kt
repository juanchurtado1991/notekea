package app.notekea.chat.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.model.ChatState
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The chat panel on screen: what it offers without a model, a source that opens its passage, Enter that sends, and
 * the model in use under the field.
 */
@OptIn(ExperimentalTestApi::class)
class ChatPanelTest {
    private fun ComposeUiTest.show(
        state: ChatState,
        intents: MutableList<ChatIntent>
    ) = setContent {
        NotekeaTheme(false) {
            Box(
                Modifier.size(WIDTH_DP.dp, HEIGHT_DP.dp)
            ) {
                ChatPanel(
                    state,
                    {
                        if (it != ChatIntent.OnShown) intents += it
                    },
                    remember { FocusRequester() }
                )
            }
        }
    }

    @Test
    fun `without a model the chat says so, offers Settings and holds no question field`() = runComposeUiTest {
        val intents = mutableListOf<ChatIntent>()

        show(ChatState(model = ModelReadiness.NO_MODEL), intents)

        onNodeWithText(NO_MODEL_TITLE).assertExists()
        onNodeWithText(MODEL_ACTION).performClick()
        val fields = onAllNodes(hasSetTextAction()).fetchSemanticsNodes()

        assertEquals(
            listOf<ChatIntent>(ChatIntent.OnModelSettingsOpen) to 0,
            intents to fields.size
        )
    }

    @Test
    fun `a source of an answer opens its passage`() = runComposeUiTest {
        val intents = mutableListOf<ChatIntent>()

        show(
            ChatPreviewData.state.copy(listOf(ChatPreviewData.answered)),
            intents
        )

        onAllNodesWithText(text = STEPS_PLACE)[0].performClick()

        assertEquals(
            listOf<ChatIntent>(
                ChatIntent.OnSourceClick(ChatPreviewData.sources[1])
            ),
            intents
        )
    }

    @Test
    fun `Enter sends the question and Shift+Enter does not`() = runComposeUiTest {
        val intents = mutableListOf<ChatIntent>()

        show(
            ChatPreviewData.state.copy(emptyList(), QUESTION),
            intents
        )

        onNode(matcher = hasSetTextAction()).run {
            performClick()

            performKeyInput {
                keyDown(Key.ShiftLeft)
                pressKey(Key.Enter)
                keyUp(Key.ShiftLeft)
            }

            performKeyInput { pressKey(Key.Enter) }
        }

        assertEquals(
            ChatIntent.OnSend,
            intents.last()
        )

        assertEquals(
            1,
            intents.count { it == ChatIntent.OnSend }
        )
    }

    @Test
    fun `the model in use shows at the field's bottom`() = runComposeUiTest {
        show(
            ChatPreviewData.state.copy(tier = ModelSize.STANDARD),
            mutableListOf()
        )

        assertEquals(
            1,
            onAllNodesWithText("Standard").fetchSemanticsNodes().size
        )
    }

    @Test
    fun `a model that failed in a turn leaves the turns shown with their Retry`() = runComposeUiTest {
        val intents = mutableListOf<ChatIntent>()

        val failed = ChatPreviewData.answered.copy(
            answer = "",
            outcome = TurnOutcome.FAILED,
            error = ChatError.Model(LlmError.EngineFailed)
        )

        show(
            ChatState(model = ModelReadiness.FAILED, entries = listOf(failed)),
            intents
        )

        onNodeWithText(RETRY).performClick()

        assertEquals(
            listOf<ChatIntent>(ChatIntent.OnRetry(failed.id)),
            intents
        )
    }

    private companion object {
        const val WIDTH_DP = 340
        const val HEIGHT_DP = 640
        const val NO_MODEL_TITLE = "No AI model yet"
        const val MODEL_ACTION = "Choose a model"
        const val STEPS_PLACE = "Arepas › Steps"
        const val QUESTION = "How long does the dough rest?"
        const val RETRY = "Try again"
    }
}
