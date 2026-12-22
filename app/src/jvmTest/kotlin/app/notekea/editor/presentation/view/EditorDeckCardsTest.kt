package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A deck's cards drawn as cards in the editor: question over answer, a click to edit it. */
@OptIn(ExperimentalTestApi::class)
class EditorDeckCardsTest {
    private val buffer = TextFieldState(BODY, TextRange(0))

    private val sent = mutableListOf<EditorIntent>()

    @Test
    fun `a deck's cards are drawn as cards, each its question and its answer apart`() = runComposeUiTest {
        show(true)
        onNodeWithText("Which formats?").assertExists()
        onNodeWithText("JSON and YAML").assertExists()
    }

    // The developer's finding of 2026-12-18: a click by the cards turned all of them into text.
    @Test
    fun `a click on a card edits it, and the cards stay cards with the cursor in their lines`() = runComposeUiTest {
        show(true)
        onNodeWithText(SECOND).performClick()

        for (cursor in listOf(BODY.indexOf(SECOND), BODY.indexOf("\nAfter"))) {
            buffer.edit { selection = TextRange(cursor) }
            waitForIdle()
            onNodeWithText(SECOND).assertExists()
        }

        assertEquals(
            listOf<EditorIntent>(EditorIntent.OnCardEdit(lineOf(SECOND))),
            sent.filterIsInstance<EditorIntent.OnCardEdit>()
        )
    }

    @Test
    fun `a card's menu edits it, adds another and takes it out of the note`() = runComposeUiTest {
        show(true)

        for (item in listOf("Edit the card…", "New card…", "Remove from the note")) {
            onAllNodesWithContentDescription(label = "Card options")[1].performClick()
            waitForIdle()
            onNodeWithText(item).performClick()
            waitForIdle()
        }

        val line = lineOf(SECOND)

        assertEquals(
            listOf(
                EditorIntent.OnCardEdit(line),
                EditorIntent.OnCardOpen,
                EditorIntent.OnCardRemove(line)
            ),
            sent.filter {
                it is EditorIntent.Card || it is EditorIntent.Piece
            }
        )
    }

    @Test
    fun `a key never takes all the cards out of the note`() = runComposeUiTest {
        show(true)
        val field = onAllNodes(matcher = hasSetTextAction())[1]
        buffer.edit { selection = TextRange(BODY.indexOf(SECOND)) }
        field.performSemanticsAction(SemanticsActions.RequestFocus)
        waitForIdle()
        field.performKeyInput { pressKey(Key.Backspace) }

        assertEquals(
            BODY,
            buffer.text.toString()
        )
    }

    private fun lineOf(question: String): IntRange {
        val start = BODY.indexOf(question)
        return start until BODY.indexOf("\n", start)
    }

    @Test
    fun `the same lines in a note that is no deck are text, as Dataview's fields`() = runComposeUiTest {
        show(false)
        val cards = onAllNodesWithText("Which formats?").fetchSemanticsNodes()
        assertTrue(cards.isEmpty())
    }

    private fun ComposeUiTest.show(isDeck: Boolean) {
        setContent {
            NotekeaTheme(false) {
                EditorContent(
                    EditorState(RelativePath(NOTE), isDeck = isDeck),
                    buffer,
                    PreviewPlatformConventions.linux,
                    { sent += it }
                )
            }
        }

        waitForIdle()
    }

    private companion object {
        const val NOTE = "Deck.md"
        const val SECOND = "Which formats?"

        const val BODY = "# Deck\n\nThe intro.\n\n#flashcards\n\n" +
            "What does KSP generate?::A serializer per DTO\n\n" +
            "Which formats?::JSON and YAML\n\nAfter the cards.\n"
    }
}
