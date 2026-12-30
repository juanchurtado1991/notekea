package app.notekea.feature.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.ChatAction
import app.notekea.feature.chat.presentation.model.ChatIntent
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ChatDayChoiceTest {
    @Test
    fun `the question names the notes, and each button sends its choice`() = runComposeUiTest {
        val intents = mutableListOf<ChatIntent>()

        setContent {
            NotekeaTheme(false) {
                ChatActionView(1, asking(ActionStatus.PROPOSED), { intents += it })
            }
        }

        onNodeWithText("Today may already have its note: Diary/28 X 2026.", substring = true).assertExists()
        onNodeWithText("Do it").assertIsNotEnabled()
        onNodeWithText("Diary/28 X 2026").performClick()
        onNodeWithText("A new note for today").performClick()
        waitForIdle()

        assertEquals(
            listOf<ChatIntent>(ChatIntent.OnActionDayChoose(1, UNCLEAR), ChatIntent.OnActionDayChoose(1, null)),
            intents
        )
    }

    @Test
    fun `a card cancelled asks no more`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                ChatActionView(1, asking(ActionStatus.CANCELLED), {})
            }
        }

        onNodeWithText("Today may already have its note", substring = true).assertDoesNotExist()
        onNodeWithText("A new note for today").assertDoesNotExist()
    }

    @Test
    fun `with the change to today's note left out nothing is asked, and Do it makes the others`() = runComposeUiTest {
        val asked = asking(ActionStatus.PROPOSED)
        val both = asked.copy(steps = asked.steps + ActionStep(ActionKind.CREATE_NOTE, title = "Trip"))
        val intents = mutableListOf<ChatIntent>()

        setContent {
            NotekeaTheme(false) {
                ChatActionView(1, both.toggled(0), { intents += it })
            }
        }

        onNodeWithText("Today may already have its note", substring = true).assertDoesNotExist()
        onNodeWithText("A new note for today").assertDoesNotExist()
        onNodeWithText("Do 1 of 2").assertIsEnabled()
        onNodeWithText("Do 1 of 2").performClick()
        waitForIdle()

        assertEquals(listOf<ChatIntent>(ChatIntent.OnActionConfirm(1)), intents)
    }

    private fun asking(status: ActionStatus): ChatAction = ChatAction(
        status,
        steps = listOf(ActionStep(ActionKind.ADD_TASK, text = "Call Ana")),
        problem = ActionProblem.DayUnclear(CalendarDate(2026, 12, 28), listOf(UNCLEAR))
    )

    private companion object {
        val UNCLEAR = RelativePath("Diary/28 X 2026.md")
    }
}
