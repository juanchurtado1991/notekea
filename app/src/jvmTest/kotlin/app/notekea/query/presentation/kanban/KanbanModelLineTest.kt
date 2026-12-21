package app.notekea.query.presentation.kanban

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.query.domain.VaultQuery
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.query.presentation.model.QueryPreviewData
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Kanban's "Describe what you want" with a model that cannot answer (the developer, 2026-12-18): one line says why,
 * with no field to write in, and Choose a model asks for Settings → AI model.
 */
@OptIn(ExperimentalTestApi::class)
class KanbanModelLineTest {
    private fun ComposeUiTest.showHeader(model: ModelReadiness, intents: MutableList<QueryIntent>) =
        setContent {
            NotekeaTheme(darkTheme = false) {
                KanbanHeader(
                    state = QueryPreviewData.state.copy(query = VaultQuery(), model = model),
                    saveTarget = null,
                    onIntent = { intents += it }
                )
            }
        }

    @Test
    fun `with no model there is no field to describe in, and Choose a model asks for its settings`() =
        runComposeUiTest {
            val intents = mutableListOf<QueryIntent>()
            showHeader(model = ModelReadiness.NO_MODEL, intents = intents)

            onAllNodes(matcher = hasSetTextAction()).assertCountEquals(expectedSize = 0)
            onNodeWithText(text = "Describing filters in words needs an AI model.").assertExists()
            onNodeWithText(text = "Choose a model").performClick()

            assertEquals(
                expected = listOf<QueryIntent>(QueryIntent.OnModelSettingsOpen),
                actual = intents
            )
        }

    @Test
    fun `not enough memory says so, not that a model is missing`() = runComposeUiTest {
        showHeader(model = ModelReadiness.NOT_ENOUGH_MEMORY, intents = mutableListOf())
        onNodeWithText(text = "Not enough memory for this model").assertExists()
    }
}
