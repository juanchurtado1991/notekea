package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A deck's cards drawn as cards in the editor: question over answer, a click to edit its line. */
@OptIn(ExperimentalTestApi::class)
class EditorDeckCardsTest {
    private val buffer = TextFieldState(initialText = BODY, initialSelection = TextRange(index = 0))

    @Test
    fun `a deck's cards are drawn as cards, each its question and its answer apart`() =
        runComposeUiTest {
            show(isDeck = true)
            onNodeWithText(text = "Which formats?").assertExists()
            onNodeWithText(text = "JSON and YAML").assertExists()
        }

    @Test
    fun `a click on a card puts the cursor at the start of its line`() = runComposeUiTest {
        show(isDeck = true)
        onNodeWithText(text = "Which formats?").performClick()
        waitForIdle()

        assertEquals(
            expected = BODY.indexOf(string = "Which formats?"),
            actual = buffer.selection.start
        )
    }

    @Test
    fun `the same lines in a note that is no deck are text, as Dataview's fields`() =
        runComposeUiTest {
            show(isDeck = false)
            val cards = onAllNodesWithText(text = "Which formats?").fetchSemanticsNodes()
            assertTrue(actual = cards.isEmpty())
        }

    private fun ComposeUiTest.show(isDeck: Boolean) {
        setContent {
            NotekeaTheme(darkTheme = false) {
                EditorContent(
                    state = EditorState(notePath = RelativePath(value = NOTE), isDeck = isDeck),
                    buffer = buffer,
                    platformConventions = PreviewPlatformConventions.linux,
                    onIntent = {}
                )
            }
        }

        waitForIdle()
    }

    private companion object {
        const val NOTE = "Deck.md"

        const val BODY = "# Deck\n\nThe intro.\n\n#flashcards\n\n" +
            "What does KSP generate?::A serializer per DTO\n\n" +
            "Which formats?::JSON and YAML\n\nAfter the cards.\n"
    }
}
