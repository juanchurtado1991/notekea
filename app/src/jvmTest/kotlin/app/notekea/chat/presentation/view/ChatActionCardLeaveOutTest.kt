package app.notekea.chat.presentation.view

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
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test

/** Each of a card's changes has a box: unchecked, Do it says how many it makes, and none disables it (design C). */
@OptIn(ExperimentalTestApi::class)
class ChatActionCardLeaveOutTest {
    @Test
    fun `unchecking changes counts them out of Do it`() = runComposeUiTest {
        var action by mutableStateOf(value = ChatPreviewData.proposed)

        setContent {
            NotekeaTheme(darkTheme = false) {
                ChatActionCard(
                    action = action,
                    onConfirm = {},
                    onCancel = {},
                    onUndo = {},
                    onToggle = { action = toggled(action = action, step = it) }
                )
            }
        }

        onNodeWithText(text = "Do it").assertExists()

        clickBox(index = 1)
        onNodeWithText(text = "Do 1 of 2").assertExists()

        clickBox(index = 0)
        onNodeWithText(text = "Do 0 of 2").assertIsNotEnabled()
    }

    private fun ComposeUiTest.clickBox(index: Int) {
        val box = SemanticsMatcher.expectValue(
            key = SemanticsProperties.Role,
            expectedValue = Role.Checkbox
        )

        onAllNodes(matcher = box)[index].performClick()
        waitForIdle()
    }
}

// [action] with [step] left out of Do it, or back in when it already was.
private fun toggled(action: ChatAction, step: Int): ChatAction {
    val left = if (step in action.left) {
        action.left - step
    } else {
        action.left + step
    }

    return action.copy(left = left)
}
