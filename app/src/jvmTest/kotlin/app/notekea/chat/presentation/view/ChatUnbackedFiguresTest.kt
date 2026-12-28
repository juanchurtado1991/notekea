package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test

/** An answer that gives figures nothing backs says which, under it. */
@OptIn(ExperimentalTestApi::class)
class ChatUnbackedFiguresTest {
    @Test
    fun `the figures nothing backs are named under the answer`() = runComposeUiTest {
        val entry = ChatPreviewData.answered.copy(answer = "It cost 470.", unbacked = listOf("470"), action = null)

        setContent {
            NotekeaTheme(false) {
                ChatMessages(listOf(entry), {})
            }
        }

        onNodeWithText(UNBACKED).assertExists()
    }

    private companion object {
        const val UNBACKED = "I could not trace these figures to anything I read or worked out: 470. Check them."
    }
}
