package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorState
import kotlin.test.Test

/** The toolbar marks the buttons of the formats the cursor is in, while the text has the keyboard. */
@OptIn(ExperimentalTestApi::class)
class EditorToolbarMarksTest {
    private val buffer = TextFieldState(
        BODY,
        TextRange(BODY.indexOf("corn"))
    )

    @Test
    fun `no button is marked while the text has no keyboard`() = runComposeUiTest {
        show()
        onNodeWithContentDescription("Bold").assertIsNotSelected()
    }

    @Test
    fun `the cursor in bold words of a checklist marks Bold and Checklist, and they follow the cursor`() =
        runComposeUiTest {
            show()

            // The body's field: the note's title is the first text field of the editor.
            onAllNodes(matcher = hasSetTextAction())[1]
                .performSemanticsAction(SemanticsActions.RequestFocus)

            waitForIdle()

            onNodeWithContentDescription("Bold").assertIsSelected()
            onNodeWithContentDescription("Checklist").assertIsSelected()
            onNodeWithContentDescription("Italic").assertIsNotSelected()

            buffer.edit { selection = TextRange(BODY.indexOf("water")) }
            waitForIdle()

            onNodeWithContentDescription("Bold").assertIsNotSelected()
            onNodeWithContentDescription("Checklist").assertIsNotSelected()
            onNodeWithContentDescription("Italic").assertIsSelected()
        }

    private fun ComposeUiTest.show() {
        setContent {
            NotekeaTheme(false) {
                EditorContent(
                    EditorState(RelativePath(NOTE)),
                    buffer,
                    PreviewPlatformConventions.linux,
                    {}
                )
            }
        }
    }

    companion object {
        private const val BODY = "- [ ] Buy **corn flour**\n\nMix it with *warm water*.\n"
        private const val NOTE = "Recipes/Arepas.md"
    }
}
