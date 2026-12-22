package app.notekea.editor.presentation.markdown

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import kotlin.test.Test
import kotlin.test.assertEquals

/** The text field shows a window of the note: what it does to the text outside its window stops at the window. */
@OptIn(ExperimentalTestApi::class)
class KeepInWindowTest {
    private val window = TextRange(
        TEXT.indexOf("two"),
        TEXT.indexOf(string = "two") + "two".length
    )

    @Test
    fun `a selection that leaves the window stops at its edges`() = runComposeUiTest {
        val buffer = buffer()

        setContent {
            BasicTextField(
                buffer,
                inputTransformation = KeepInWindow { window }
            )
        }

        onNode(matcher = hasSetTextAction()).performTextInputSelection(
            TextRange(0, TEXT.length)
        )

        assertEquals(window, buffer.selection)
    }

    @Test
    fun `a change that reaches outside the window deletes only its part of the window`() = runComposeUiTest {
        val buffer = buffer()

        setContent {
            BasicTextField(
                buffer,
                inputTransformation = KeepInWindow { window }
            )
        }

        onNode(matcher = hasSetTextAction()).performTextReplacement("")

        assertEquals(
            "one\n\n\n\nthree",
            buffer.text.toString()
        )

        assertEquals(TextRange(window.min), buffer.selection)
    }

    @Test
    fun `text typed inside the window goes in`() = runComposeUiTest {
        val buffer = buffer()

        setContent {
            BasicTextField(
                buffer,
                inputTransformation = KeepInWindow { window }
            )
        }

        onNode(matcher = hasSetTextAction()).performTextInput("2")

        assertEquals(
            "one\n\n2two\n\nthree",
            buffer.text.toString()
        )
    }

    private fun buffer() = TextFieldState(
        TEXT,
        TextRange(window.min)
    )

    companion object {
        private const val TEXT = "one\n\ntwo\n\nthree"
    }
}
