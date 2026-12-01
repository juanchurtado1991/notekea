package app.notekea.chat.presentation.view

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** A line of the chat's memory offers Forget without a mouse: by keyboard, by touch and to a screen reader. */
@OptIn(ExperimentalTestApi::class)
class ChatMemoryStepTest {
    private fun ComposeUiTest.show(onForget: () -> Unit) = setContent {
        NotekeaTheme(darkTheme = false) { ChatMemoryStep(text = LINE, onForget = onForget) }
    }

    @Test
    fun `the keyboard's focus on the line shows Forget, which forgets it`() = runComposeUiTest {
        var forgotten = 0

        show(onForget = {
            forgotten++
        })

        onNodeWithText(text = FORGET).assertDoesNotExist()
        onNode(matcher = canTakeFocus).performSemanticsAction(key = SemanticsActions.RequestFocus)
        onNodeWithText(text = FORGET).performClick()

        assertEquals(expected = 1, actual = forgotten)
    }

    @Test
    fun `a tap on the line shows Forget`() = runComposeUiTest {
        show(onForget = {})
        onNodeWithText(text = LINE).performTouchInput { click() }
        onNodeWithText(text = FORGET).assertExists()
    }

    @Test
    fun `a screen reader gets Forget as an action of the line`() = runComposeUiTest {
        var forgotten = 0

        show(onForget = {
            forgotten++
        })

        val actions = onNode(matcher = hasForget)
            .fetchSemanticsNode()
            .config
            .getOrNull(key = SemanticsActions.CustomActions)
            .orEmpty()

        runOnIdle {
            actions.first { it.label == FORGET }.action()
        }

        assertEquals(expected = 1, actual = forgotten)
    }

    private companion object {
        const val LINE = "From your memory: \"Laura\" is [[Laura Castro]]"
        const val FORGET = "Forget"

        val canTakeFocus = SemanticsMatcher.keyIsDefined(key = SemanticsActions.RequestFocus)

        val hasForget = SemanticsMatcher(description = "has the action $FORGET") { node ->
            node
                .config
                .getOrNull(key = SemanticsActions.CustomActions)
                .orEmpty()
                .any { it.label == FORGET }
        }
    }
}
