package app.notekea.settings.presentation.help

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.settings.domain.SettingsPlace
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Ask about Settings with a model that cannot answer (the developer, 2026-12-18): the chat's notice takes the place
 * of the field, and Choose a model shows Settings → AI model.
 */
@OptIn(ExperimentalTestApi::class)
class SettingsHelpBarTest {
    @Test
    fun `without memory for the model there is no field, and Choose a model shows the AI model section`() =
        runComposeUiTest {
            val shown = mutableListOf<SettingsPlace>()

            setContent {
                NotekeaTheme(darkTheme = false) {
                    SettingsHelpBar(
                        state = SettingsHelpState(model = ModelReadiness.NOT_ENOUGH_MEMORY),
                        isSync = false,
                        onDraftChange = {},
                        onAsk = {},
                        onStop = {},
                        onShow = { shown += it }
                    )
                }
            }

            onAllNodes(matcher = hasSetTextAction()).assertCountEquals(expectedSize = 0)
            onNodeWithText(text = "Not enough memory for this model").assertExists()
            onNodeWithText(text = "Choose a model").performClick()

            assertEquals(expected = listOf(SettingsPlace.AI_MODEL_SIZE), actual = shown)
        }

    @Test
    fun `a model that answers keeps the field`() = runComposeUiTest {
        setContent {
            NotekeaTheme(darkTheme = false) {
                SettingsHelpBar(
                    state = SettingsHelpState(model = ModelReadiness.READY),
                    isSync = false,
                    onDraftChange = {},
                    onAsk = {},
                    onStop = {},
                    onShow = {}
                )
            }
        }

        onAllNodes(matcher = hasSetTextAction()).assertCountEquals(expectedSize = 1)
    }
}
