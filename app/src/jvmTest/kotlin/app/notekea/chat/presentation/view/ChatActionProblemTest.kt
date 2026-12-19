package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test

/** Why a change could not be proposed, as the chat says it. */
@OptIn(ExperimentalTestApi::class)
class ChatActionProblemTest {
    // The code review of 2026-12-02: it said there was no note called by the page's address.
    @Test
    fun `a page that was not read is said to be a page not read, not a note that is missing`() =
        runComposeUiTest {
            val action = ChatAction(
                status = ActionStatus.FAILED,
                problem = ActionProblem.PageUnread(url = PAGE)
            )

            setContent {
                NotekeaTheme(darkTheme = false) {
                    ChatActionView(entryId = 1, action = action, onIntent = {})
                }
            }

            onNodeWithText(text = UNREAD).assertExists()
        }

    private companion object {
        const val PAGE = "https://es.wikipedia.org/wiki/Arepa"
        const val UNREAD =
            "The page $PAGE was not read in this turn, so nothing is written from it."
    }
}
