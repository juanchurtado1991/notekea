package app.notekea.chat.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.actions.DonePlan
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test

/** Undo is offered only where something can be taken back. */
@OptIn(ExperimentalTestApi::class)
class ChatActionCardUndoTest {
    @Test
    fun `a done card offers Undo when some of it can be taken back`() = runComposeUiTest {
        setContent { DoneCard(true) }
        onNodeWithText("Undo").assertExists()
    }

    @Test
    fun `a done card with nothing to take back offers none`() = runComposeUiTest {
        setContent { DoneCard(false) }
        onNodeWithText("Undo").assertDoesNotExist()
    }

    @Composable
    private fun DoneCard(canUndo: Boolean) {
        NotekeaTheme(false) {
            ChatActionCard(
                1L,
                ChatPreviewData.proposed.copy(ActionStatus.DONE, done = DonePlan(1, canUndo = canUndo)),
                {}
            )
        }
    }
}
