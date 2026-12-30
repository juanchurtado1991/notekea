package app.notekea.feature.chat.presentation.view

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.presentation.model.ChatAction
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.model.ChatPreviewData
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ChatActionCardLeaveOutTest {
    @Test
    fun `unchecking changes counts them out of Do it`() = runComposeUiTest {
        var action by mutableStateOf(ChatPreviewData.proposed)

        setContent {
            NotekeaTheme(false) {
                ChatActionCard(
                    1,
                    action,
                    { if (it is ChatIntent.OnActionStepToggle) action = toggled(action, it.step) }
                )
            }
        }

        onNodeWithText("Do it").assertExists()

        clickBox(1)
        onNodeWithText("Do 1 of 2").assertExists()

        clickBox(0)
        onNodeWithText("Do 0 of 2").assertIsNotEnabled()
    }

    private fun ComposeUiTest.clickBox(index: Int) {
        val box = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)

        onAllNodes(matcher = box)[index].performClick()
        waitForIdle()
    }
}

private fun toggled(action: ChatAction, step: Int): ChatAction {
    val left = if (step in action.left) {
        action.left - step
    } else {
        action.left + step
    }

    return action.copy(left = left)
}
