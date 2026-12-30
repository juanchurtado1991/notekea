package app.notekea.feature.chat.presentation.view

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.presentation.model.AgentMoveLine
import app.notekea.feature.chat.presentation.model.ChatGoal
import app.notekea.feature.chat.presentation.model.ChatPreviewData
import app.notekea.feature.chat.presentation.model.ChatStep
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ChatTasksTest {
    @Test
    fun `the steps fold under the goal, and open counted`() = runComposeUiTest {
        val read = AgentMoveLine(ReadTool.NAME, "CV Daniela")

        val written = AgentMoveLine(
            "write_note",
            "Perfil de Daniela",
            true
        )

        val entry = ChatPreviewData.answered.copy(
            passed = listOf(ChatStep.PLANNING),
            moves = listOf(read, read, read, written),
            goal = ChatGoal.WRITE
        )

        setContent {
            NotekeaTheme(false) {
                CompositionLocalProvider(LocalReplyLanguage provides ReplyLanguage.SPANISH) {
                    ChatTasks(entry)
                }
            }
        }

        onNodeWithText("Escribir en tus notas · Pasos: 2").assertExists()
        onNodeWithText("Leí CV Daniela").assertDoesNotExist()

        onNodeWithText("Escribir en tus notas · Pasos: 2").performClick()

        onNodeWithText("Leí CV Daniela").assertExists()
        onNodeWithText("×3").assertExists()
        onNodeWithText("Preparé Perfil de Daniela").assertExists()
    }

    @Test
    fun `a reply that made no move shows no steps`() = runComposeUiTest {
        val entry = ChatPreviewData.answered.copy(passed = listOf(ChatStep.PLANNING, ChatStep.WRITING))

        setContent {
            NotekeaTheme(false) { ChatTasks(entry) }
        }

        onNodeWithText("Steps", true).assertDoesNotExist()
    }
}
