package app.notekea.feature.chat.presentation.view

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatPreviewData
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ChatAnswerCutTest {
    @Test
    fun `an answer that was cut says so under it, and one that ended does not`() = runComposeUiTest {
        val whole = ChatPreviewData.answered.copy(answer = "1. Ana brings the chairs.", action = null)
        var entry by mutableStateOf(whole.copy(isCut = true))

        setContent {
            NotekeaTheme(false) {
                ChatMessages(listOf(entry), {})
            }
        }

        onNodeWithText(CUT).assertExists()

        entry = whole
        onNodeWithText(CUT).assertDoesNotExist()
    }

    private companion object {
        const val CUT = "This answer was too long and ends here. Ask about one part to get the rest."
    }
}
