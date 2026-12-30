package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import app.notekea.core.common.markdown.ListGlyphs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class EditorUnderBlockTest {
    private val buffer = TextFieldState(BODY, TextRange(BODY.length))

    @Test
    fun `two lines under a callout it is drawn, and the field holds only the lines under it`() = runComposeUiTest {
        showEditor(buffer)
        assertEquals("", fieldText())
        assertTrue(drawn("Rest the dough").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `one line under it the callout is in the field, without its marks`() = runComposeUiTest {
        showEditor(buffer)

        buffer.edit { selection = TextRange(BODY.length - 1) }
        waitForIdle()

        assertEquals(ListGlyphs.ICON_ROOM + "Tip\nRest the dough\n\n", fieldText())
    }

    @Test
    fun `what is typed under the drawn block goes after it, and a click on the block makes it text again`() =
        runComposeUiTest {
            showEditor(buffer)

            field().performTextInput("Next")
            waitForIdle()

            assertEquals(BODY + "Next" to "Next", buffer.text.toString() to fieldText())

            drawn(text = "Rest the dough")[0].performMouseInput { click() }
            waitForIdle()

            assertTrue(buffer.selection.start <= BODY.trimEnd().length)
        }

    private fun ComposeUiTest.drawn(text: String) = onAllNodes(
        hasText(text = text, substring = true) and !hasSetTextAction()
    )

    companion object {
        private const val BODY = "# Arepas\n\n> [!tip] Tip\n> Rest the dough\n\n"
    }
}
