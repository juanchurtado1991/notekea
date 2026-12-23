package app.notekea.core.notes.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** A list property edited by its chips and its field. */
@OptIn(ExperimentalTestApi::class)
class PropertyItemsScreenTest {
    @Test
    fun `a tag removed while another is half written stays out, and the half written one goes in`() = runComposeUiTest {
        var value by mutableStateOf<PropertyValue>(PropertyValue.Items(listOf("recipe", "breakfast")))

        setContent {
            NotekeaTheme(false) {
                PropertyValueEditor(NoteProperty("tags", value), { value = it }, null)
            }
        }

        onNode(hasSetTextAction()).performClick()
        onNode(hasSetTextAction()).performTextInput("lun")
        onAllNodesWithContentDescription("Remove")[0].performClick()
        waitForIdle()

        assertEquals<PropertyValue>(PropertyValue.Items(listOf("breakfast", "lun")), value)
    }
}
