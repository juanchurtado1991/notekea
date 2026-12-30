package app.notekea.core.designsystem.components.feedback

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import app.notekea.core.designsystem.theme.NotekeaTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class NotekeaTooltipTest {
    @Test
    fun `a press on selectable text with a tooltip shown does not crash`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                SelectionContainer {
                    Column {
                        Text(ANSWER)
                        NotekeaTooltip(PASSAGE) { Text(CITATION) }
                    }
                }
            }
        }

        onNodeWithText(text = CITATION).performMouseInput { moveTo(center) }
        // Shown for a while of real time only, so it is waited for and not a time.
        waitUntilAtLeastOneExists(hasText(PASSAGE), WAIT_MILLIS)

        onNodeWithText(text = ANSWER).performMouseInput { click() }
        waitForIdle()
    }

    private companion object {
        const val ANSWER = "The developer is Fidelis"
        const val CITATION = "1"
        const val PASSAGE = "Developed by Fidelis in San José Villanueva."
        const val WAIT_MILLIS = 5_000L
    }
}
