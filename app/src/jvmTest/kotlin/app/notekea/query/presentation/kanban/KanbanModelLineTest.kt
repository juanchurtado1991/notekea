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
    private fun ComposeUiTest.showHeader(model: ModelReadiness, intents: MutableList<QueryIntent>) = setContent {
        NotekeaTheme(false) {
            KanbanHeader(
                QueryPreviewData.state.copy(VaultQuery(), model = model),
                null,
                { intents += it }
            )
        }
    }

    @Test
    fun `with no model there is no field to describe in, and Choose a model asks for its settings`() =
        runComposeUiTest {
            val intents = mutableListOf<QueryIntent>()
            showHeader(ModelReadiness.NO_MODEL, intents)

            onAllNodes(matcher = hasSetTextAction()).assertCountEquals(0)
            onNodeWithText("Describing filters in words needs an AI model.").assertExists()
            onNodeWithText("Choose a model").performClick()

            assertEquals(
                listOf<QueryIntent>(QueryIntent.OnModelSettingsOpen),
                intents
            )
        }

    @Test
    fun `not enough memory says so, not that a model is missing`() = runComposeUiTest {
        showHeader(ModelReadiness.NOT_ENOUGH_MEMORY, mutableListOf())
        onNodeWithText("Not enough memory for this model").assertExists()
    }
}
