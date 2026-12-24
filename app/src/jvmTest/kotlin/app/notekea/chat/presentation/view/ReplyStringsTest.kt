package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.AppLocale
import kotlin.test.AfterTest
import kotlin.test.Test

/** The app's own lines under a question, on screen. */
@OptIn(ExperimentalTestApi::class)
class ReplyStringsTest {
    @AfterTest
    fun tearDown() {
        AppLocale.apply(AppLanguage.SYSTEM)
    }

    @Test
    fun `a turn whose language was never told shows its lines in the app's`() = runComposeUiTest {
        AppLocale.apply(AppLanguage.SPANISH)

        val untold = ChatEntry(
            1,
            "Sintra?",
            ChatScope.VAULT,
            ChatStep.WRITING,
            "",
            emptyList(),
            null,
            TurnOutcome.NOT_FOUND,
            null,
            spoken = null
        )

        setContent {
            NotekeaTheme(false) { ChatMessages(listOf(untold), {}) }
        }

        onNodeWithText("No encontré esto en tus notas.").assertExists()
    }
}
