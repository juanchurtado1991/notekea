package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.web.domain.WebSearchProblem
import kotlin.test.Test

/** A web that could not be reached is said by the app itself, however the turn ends. */
@OptIn(ExperimentalTestApi::class)
class ChatWebProblemTest {
    @Test
    fun `the web not reached is said under what was not found`() =
        assertSaid(unreached.copy(outcome = TurnOutcome.NOT_FOUND))

    @Test
    fun `the web not reached is said under an answer`() = assertSaid(unreached)

    @Test
    fun `the web not reached is said with a card`() =
        assertSaid(unreached.copy(outcome = TurnOutcome.ACTED, action = ChatPreviewData.proposed))

    private fun assertSaid(entry: ChatEntry) = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                ChatMessages(listOf(entry), {})
            }
        }

        onNodeWithText(UNREACHED).assertExists()
    }

    private companion object {
        val unreached = ChatPreviewData.answered.copy(webProblem = WebSearchProblem.OFFLINE, action = null)
        const val UNREACHED = "I couldn't reach the web. Check the connection and ask me again."
    }
}
