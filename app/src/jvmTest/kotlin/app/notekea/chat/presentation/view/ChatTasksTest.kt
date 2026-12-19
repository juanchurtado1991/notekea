package app.notekea.chat.presentation.view

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.presentation.model.AgentMoveLine
import app.notekea.chat.presentation.model.ChatGoal
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test

/**
 * The developer's screenshot of 2026-12-07: fifteen lines of steps, "Looked at the tasks" seven times, in English in
 * a Spanish chat. They fold under one line with the goal, in the chat's language, a move made again counted.
 */
@OptIn(ExperimentalTestApi::class)
class ChatTasksTest {
    @Test
    fun `the steps fold under the goal, and open counted`() = runComposeUiTest {
        val read = AgentMoveLine(move = ReadTool.NAME, target = "CV Daniela")

        val written = AgentMoveLine(
            move = "write_note",
            target = "Perfil de Daniela",
            isChange = true
        )

        val entry = ChatPreviewData.writing.copy(
            step = ChatStep.DONE,
            passed = listOf(ChatStep.PLANNING),
            moves = listOf(read, read, read, written),
            goal = ChatGoal.WRITE
        )

        setContent {
            NotekeaTheme(darkTheme = false) {
                CompositionLocalProvider(LocalReplyLanguage provides ReplyLanguage.SPANISH) {
                    ChatTasks(entry = entry)
                }
            }
        }

        onNodeWithText(text = "Escribir en tus notas · Pasos: 2").assertExists()
        onNodeWithText(text = "Leí CV Daniela").assertDoesNotExist()

        onNodeWithText(text = "Escribir en tus notas · Pasos: 2").performClick()

        onNodeWithText(text = "Leí CV Daniela").assertExists()
        onNodeWithText(text = "×3").assertExists()
        onNodeWithText(text = "Preparé Perfil de Daniela").assertExists()
    }

    // The review of 2026-12-07: a greeting got "What I did · 2 steps". A reply that made no move folds nothing.
    @Test
    fun `a reply that made no move shows no steps`() = runComposeUiTest {
        val entry = ChatPreviewData.writing.copy(
            step = ChatStep.DONE,
            passed = listOf(ChatStep.PLANNING, ChatStep.WRITING)
        )

        setContent {
            NotekeaTheme(darkTheme = false) { ChatTasks(entry = entry) }
        }

        onNodeWithText(text = "Steps", substring = true).assertDoesNotExist()
    }
}
