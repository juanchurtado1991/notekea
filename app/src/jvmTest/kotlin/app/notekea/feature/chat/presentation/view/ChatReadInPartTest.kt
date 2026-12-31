package app.notekea.feature.chat.presentation.view

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatPreviewData
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ChatReadInPartTest {
    @Test
    fun `the notes read only in part are named under an answer, also one not found`() = runComposeUiTest {
        val whole = ChatPreviewData.answered.copy(answer = "1. Ana brings the chairs.", action = null)
        var entry by mutableStateOf(whole.copy(readInPart = listOf("Meeting", "Lease")))

        setContent {
            NotekeaTheme(false) {
                ChatMessages(listOf(entry), {})
            }
        }

        onNodeWithText(TOLD).assertExists()

        entry = entry.copy(answer = "", outcome = TurnOutcome.NOT_FOUND)
        val notFound = onNodeWithText(NOT_FOUND).getUnclippedBoundsInRoot()
        assertTrue(onNodeWithText(TOLD).getUnclippedBoundsInRoot().top >= notFound.bottom)

        entry = entry.copy(answer = "1. Ana", isAnswered = true, outcome = TurnOutcome.ACTED)
        onNodeWithText(TOLD).assertExists()

        entry = whole
        onNodeWithText(TOLD).assertDoesNotExist()
    }

    private companion object {
        const val NOT_FOUND = "I couldn't find this in your notes."
        const val TOLD = "I read only parts of Meeting, Lease. What I did not read may change this."
    }
}
