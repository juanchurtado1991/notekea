package app.notekea.feature.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatPreviewData
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ChatUnbackedFiguresTest {
    @Test
    fun `the figures nothing backs are named under the answer`() = assertSaid(answered)

    @Test
    fun `they are named with the answer's tables, and with a card`() {
        assertSaid(answered.copy(action = ChatPreviewData.found))
        assertSaid(answered.copy(outcome = TurnOutcome.ACTED, action = ChatPreviewData.proposed))
    }

    private fun assertSaid(entry: ChatEntry) = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                ChatMessages(listOf(entry), {})
            }
        }

        onNodeWithText(UNBACKED).assertExists()
    }

    private companion object {
        val answered = ChatPreviewData.answered.copy(answer = "It cost 470.", unbacked = listOf("470"), action = null)
        const val UNBACKED = "I could not trace these figures to anything I read or worked out: 470. Check them."
    }
}
