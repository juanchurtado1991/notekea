package app.notekea.feature.settings.presentation.about

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.platform.LocalLinkOpening
import app.notekea.core.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ReportProblemTest {
    @Test
    fun `Report a problem copies the details and opens the form, and says an account is needed`() = runComposeUiTest {
        val done = mutableListOf<Any>()

        setContent {
            NotekeaTheme(false) {
                CompositionLocalProvider(LocalLinkOpening provides { done += it }) {
                    Column { ReportProblem(AboutState(), { done += it }) }
                }
            }
        }

        onNodeWithText("You need a free GitHub account", true).assertExists()
        onNodeWithText("Open the form").performClick()

        assertEquals(listOf(AboutIntent.OnReportProblem, FORM), done)
    }

    private companion object {
        const val FORM = "https://github.com/juanchurtado1991/notekea/issues/new?template=bug_report.yml"
    }
}
