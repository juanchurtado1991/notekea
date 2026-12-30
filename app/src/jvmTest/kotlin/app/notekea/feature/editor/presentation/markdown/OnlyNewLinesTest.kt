package app.notekea.feature.editor.presentation.markdown

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class OnlyNewLinesTest {
    @Test
    fun `Windows breaks that reach the field by themselves keep only their new line`() = runComposeUiTest {
        val buffer = TextFieldState("Start\n")

        setContent { BasicTextField(buffer, inputTransformation = OnlyNewLines) }

        onNode(matcher = hasSetTextAction()).performTextInput("one\r\ntwo\r\n")

        assertEquals("Start\none\ntwo\n", buffer.text.toString())
    }
}
