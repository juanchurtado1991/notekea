package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.ChatError
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test

/** A failed turn says why it failed: a page out of reach is no stopped model. */
@OptIn(ExperimentalTestApi::class)
class ChatFailedTest {
    @Test
    fun `a clip that reached no page says the page could not be reached`() = runComposeUiTest {
        setContent {
            NotekeaTheme(darkTheme = false) { ChatFailed(error = ChatError.Clip) {} }
        }

        onNodeWithText(text = PAGE_OFFLINE).assertExists()
    }

    private companion object {
        const val PAGE_OFFLINE =
            "The page could not be reached. Check the connection and the address."
    }
}
