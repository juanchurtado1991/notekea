package app.notekea.feature.clips.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.clips.domain.update.UpdateStep
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class WebUpdateStatusTest {
    @Test
    fun `while pages are read the bar says which of how many, a click shows the dialog, and it leaves at the end`() =
        runComposeUiTest {
            val intents = mutableListOf<ClipIntent>()

            var state by mutableStateOf(ClipUpdateState(UpdateStep.Reading(11, 45, "https://x.com/docs")))

            setContent {
                NotekeaTheme(false) {
                    WebUpdateStatus(state, { intents += it })
                }
            }

            onNodeWithText("Web sources · 12 of 45").performClick()
            state = state.copy(step = UpdateStep.Done())
            waitForIdle()

            onNodeWithText("Web sources", true).assertDoesNotExist()

            assertEquals(listOf<ClipIntent>(ClipIntent.OnUpdateShow), intents)
        }
}
