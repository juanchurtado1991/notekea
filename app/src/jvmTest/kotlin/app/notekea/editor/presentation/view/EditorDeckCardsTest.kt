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
    private val buffer = TextFieldState(initialText = BODY, initialSelection = TextRange(index = 0))

    private val sent = mutableListOf<EditorIntent>()

    @Test
    fun `a deck's cards are drawn as cards, each its question and its answer apart`() =
        runComposeUiTest {
            show(isDeck = true)
            onNodeWithText(text = "Which formats?").assertExists()
            onNodeWithText(text = "JSON and YAML").assertExists()
        }

    // The developer's finding of 2026-12-18: a click by the cards turned all of them into text.
    @Test
    fun `a click on a card edits it, and the cards stay cards with the cursor in their lines`() =
        runComposeUiTest {
            show(isDeck = true)
            onNodeWithText(text = SECOND).performClick()

            for (cursor in listOf(BODY.indexOf(string = SECOND), BODY.indexOf(string = "\nAfter"))) {
                buffer.edit { selection = TextRange(index = cursor) }
                waitForIdle()
                onNodeWithText(text = SECOND).assertExists()
            }

            assertEquals(
                expected = listOf<EditorIntent>(EditorIntent.OnCardEdit(range = lineOf(SECOND))),
                actual = sent.filterIsInstance<EditorIntent.OnCardEdit>()
            )
        }

    @Test
    fun `a card's menu edits it, adds another and takes it out of the note`() = runComposeUiTest {
        show(isDeck = true)

        for (item in listOf("Edit the card…", "New card…", "Remove from the note")) {
            onAllNodesWithContentDescription(label = "Card options")[1].performClick()
            waitForIdle()
            onNodeWithText(text = item).performClick()
            waitForIdle()
        }

        val line = lineOf(question = SECOND)

        assertEquals(
            expected = listOf(
                EditorIntent.OnCardEdit(range = line),
                EditorIntent.OnCardOpen,
                EditorIntent.OnCardRemove(range = line)
            ),
            actual = sent.filter {
                it is EditorIntent.Card || it is EditorIntent.Piece
            }
        )
    }

    @Test
    fun `a key never takes all the cards out of the note`() = runComposeUiTest {
        show(isDeck = true)
        val field = onAllNodes(matcher = hasSetTextAction())[1]
        buffer.edit { selection = TextRange(index = BODY.indexOf(string = SECOND)) }
        field.performSemanticsAction(key = SemanticsActions.RequestFocus)
        waitForIdle()
        field.performKeyInput { pressKey(key = Key.Backspace) }

        assertEquals(
            expected = BODY,
            actual = buffer.text.toString()
        )
    }

    private fun lineOf(question: String): IntRange {
        val start = BODY.indexOf(string = question)
        return start until BODY.indexOf(string = "\n", startIndex = start)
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
                    onIntent = { sent += it }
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
