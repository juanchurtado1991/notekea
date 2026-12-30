package app.notekea.feature.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.domain.ChatError
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ChatFailedTest {
    @Test
    fun `a clip that reached no page says the page could not be reached`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) { ChatFailed(ChatError.Clip) {} }
        }

        onNodeWithText(PAGE_OFFLINE).assertExists()
    }

    private companion object {
        const val PAGE_OFFLINE = "The page could not be reached. Check the connection and the address."
    }
}
