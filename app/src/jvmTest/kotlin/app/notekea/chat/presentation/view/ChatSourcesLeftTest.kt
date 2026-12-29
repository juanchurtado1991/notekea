package app.notekea.chat.presentation.view

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.sources.FoundSource
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.domain.WebResult
import kotlin.test.Test

/** The sources left under a page that could not be read are not told as just found, nor as ticked already. */
@OptIn(ExperimentalTestApi::class)
class ChatSourcesLeftTest {
    @Test
    fun `the sources left are offered as those to read in its place`() = runComposeUiTest {
        val source = FoundSource(WebResult("Riego", "https://www.ucr.ac.cr/riego", ""), SourceTrust.Trust.TRUSTED)
        val failed = ChatAction(ActionStatus.FAILED, problem = ActionProblem.PageFailed(PageProblem.ASKS_LATER))

        setContent {
            NotekeaTheme(false) {
                CompositionLocalProvider(LocalReplyLanguage provides ReplyLanguage.of("¿cuánto se riega el tomate?")) {
                    ChatFoundSources(ChatPreviewData.answered.copy(action = failed, foundSources = listOf(source)), {})
                }
            }
        }

        onNodeWithText("Las otras fuentes que encontré").assertExists()
        onNodeWithText("Marca las que quieras que lea en su lugar.").assertExists()
    }
}
