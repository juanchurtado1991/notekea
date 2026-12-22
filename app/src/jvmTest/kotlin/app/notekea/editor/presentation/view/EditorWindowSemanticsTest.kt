package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The editor's text field shows only the cursor's block, but what it tells a screen reader and the Auto-Test is the
 * whole note: its text, and a selection counted from the note's start.
 */
@OptIn(ExperimentalTestApi::class)
class EditorWindowSemanticsTest {
    @Test
    fun `the field reads, selects and replaces the whole note`() = runComposeUiTest {
        val buffer = TextFieldState(BODY, TextRange(0))

        setContent {
            NotekeaTheme(false) {
                EditorContent(
                    EditorState(RelativePath("Arepas.md")),
                    buffer,
                    PreviewPlatformConventions.linux,
                    {}
                )
            }
        }

        val field = onNode(hasSetTextAction() and hasContentDescription("Note text"))

        val serve = BODY.indexOf(SERVE)

        assertEquals(
            BODY,
            field
                .fetchSemanticsNode()
                .config
                .getOrNull(SemanticsProperties.EditableText)
                ?.text
        )

        field.performTextInputSelection(TextRange(serve))

        assertEquals(TextRange(serve), buffer.selection)

        assertEquals(
            TextRange(serve),
            field
                .fetchSemanticsNode()
                .config
                .getOrNull(SemanticsProperties.TextSelectionRange)
        )

        field.performTextInput("Then: ")

        assertEquals(
            BODY.replace(SERVE, "Then: $SERVE"),
            buffer.text.toString()
        )

        field.performTextReplacement("# Cachapas\r\n\r\nSweet corn.")

        assertEquals(
            "# Cachapas\n\nSweet corn.",
            buffer.text.toString()
        )
    }

    companion object {
        private const val SERVE = "Serve hot."
        private const val BODY = "# Arepas\n\nMix the corn flour.\n\nRest the dough.\n\n$SERVE"
    }
}
