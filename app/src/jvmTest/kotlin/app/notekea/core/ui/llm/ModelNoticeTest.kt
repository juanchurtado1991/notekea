package app.notekea.core.ui.llm

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.llm.domain.ModelReadiness
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ModelNoticeTest {
    @Test
    fun `a model that no longer fits asks for a smaller one, not for another computer`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) { ModelNotice(ModelReadiness.MODEL_TOO_LARGE, {}) }
        }

        assertEquals(
            listOf(1, 1, 0),
            listOf("Choose a smaller one", "Choose a model", "Not enough memory for the AI").map {
                onAllNodesWithText(it, true).fetchSemanticsNodes().size
            }
        )
    }

    @Test
    fun `what Beta means is read aloud, not only shown under the mouse`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) { ChatBetaChip() }
        }

        onNodeWithContentDescription("can get things wrong", true).assertExists()
    }
}
