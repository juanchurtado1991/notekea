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
                NotekeaTheme(false) {
                    SettingsHelpBar(
                        SettingsHelpState(model = ModelReadiness.NOT_ENOUGH_MEMORY),
                        false,
                        {},
                        {},
                        {},
                        { shown += it }
                    )
                }
            }

            onAllNodes(matcher = hasSetTextAction()).assertCountEquals(0)
            onNodeWithText("Not enough memory for this model").assertExists()
            onNodeWithText("Choose a model").performClick()

            assertEquals(listOf(SettingsPlace.AI_MODEL_SIZE), shown)
        }

    @Test
    fun `a model that answers keeps the field`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                SettingsHelpBar(
                    SettingsHelpState(model = ModelReadiness.READY),
                    false,
                    {},
                    {},
                    {},
                    {}
                )
            }
        }

        onAllNodes(matcher = hasSetTextAction()).assertCountEquals(1)
    }
}
