package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.notes.domain.text.OutlineHeading
import app.notekea.feature.editor.presentation.model.EditorState
import app.notekea.feature.editor.presentation.outline.OutlineTracker
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class EditorOutlineRevealTest {
    @Test
    fun `a heading chosen in the outline stays the current one once its line takes the keyboard`() = runComposeUiTest {
        val buffer = TextFieldState(BODY, TextRange(0))

        val tracker = OutlineTracker()
        val focus = FocusRequester()

        setContent {
            NotekeaTheme(false) {
                EditorContent(
                    EditorState(RelativePath(NOTE), outline = OUTLINE),
                    buffer,
                    PreviewPlatformConventions.linux,
                    {},
                    textFocusRequester = focus,
                    outlineTracker = tracker
                )
            }
        }

        waitForIdle()

        val chosen = OUTLINE[CHOSEN]

        runOnIdle {
            buffer.edit {
                selection = TextRange(chosen.offset + chosen.text.length + MARK.length)
            }

            tracker.reveal(chosen)
            focus.requestFocus()
        }

        waitForIdle()

        assertEquals(CHOSEN, tracker.current)
    }

    private companion object {
        const val CHOSEN = 6
        const val MARK = "## "
        const val NOTE = "Recipes/Arepas.md"
        const val SECTIONS = 12

        val BODY = (0 until SECTIONS).joinToString("") { section ->
            "${MARK}Section $section\n\nMix the corn flour.\n\nAdd the warm water.\n\nKnead the dough.\n\n"
        }

        val OUTLINE = (0 until SECTIONS).map { section ->
            val text = "Section $section"

            OutlineHeading(
                2,
                text,
                BODY.indexOf(MARK + text),
                0
            )
        }
    }
}
