package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.domain.EmbedFinder
import app.notekea.editor.presentation.attachments.AttachmentView
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * An embedded file, code and a query are always cards: the keys select one whole, go past it, add a line under it or
 * take it out of the note, and its button edits it. Asked for by the developer on 2026-12-18.
 */
@OptIn(ExperimentalTestApi::class)
class EditorBlockCardTest {
    private val sent = mutableListOf<EditorIntent>()

    @Test
    fun `with the cursor in a file or in code it is drawn, and no text of it is shown`() =
        runComposeUiTest {
            val buffer = show()

            val counts = listOf(FILE_START, CODE_START + 5).map { cursor ->
                buffer.edit { selection = TextRange(index = cursor) }
                waitForIdle()

                listOf(NAME, "val a = 1").map {
                    onAllNodes(matcher = hasText(text = it)).fetchSemanticsNodes().size
                }
            }

            assertEquals(
                expected = listOf(listOf(1, 1), listOf(1, 1)),
                actual = counts
            )
        }

    @Test
    fun `the arrows select a card whole and then leave it`() = runComposeUiTest {
        val buffer = show()
        buffer.edit { selection = TextRange(index = FILE_START - 1) }
        focus()

        val places = (1..2).map {
            field().performKeyInput { pressKey(key = Key.DirectionDown) }
            waitForIdle()
            buffer.selection
        }

        field().performKeyInput { pressKey(key = Key.DirectionUp) }
        waitForIdle()

        val file = TextRange(
            start = FILE_START,
            end = FILE_START + FILE.length
        )

        assertEquals(
            expected = listOf(file, TextRange(index = file.end + 1), file),
            actual = places + buffer.selection
        )
    }

    @Test
    fun `enter adds a line under a card, backspace takes it from the note, and typing does not touch it`() =
        runComposeUiTest {
            val buffer = show()
            select(buffer = buffer)
            field().performTextInput(text = "x")
            val typed = buffer.text.toString()
            field().performKeyInput { pressKey(key = Key.Enter) }
            val added = buffer.text.toString() to buffer.selection
            select(buffer = buffer)
            field().performKeyInput { pressKey(key = Key.Backspace) }

            assertEquals(
                expected = listOf(
                    BODY,
                    BODY.replace(FILE, "$FILE\n") to TextRange(FILE_START + FILE.length + 1),
                    EditorIntent.OnCardRemove(range = FILE_START until FILE_START + FILE.length)
                ),
                actual = listOf(typed, added, sent.filterIsInstance<EditorIntent.Piece>().last())
            )
        }

    @Test
    fun `backspace in the text under a card selects it instead of joining them`() =
        runComposeUiTest {
            val buffer = show()
            buffer.edit { selection = TextRange(index = BODY.indexOf(string = "After")) }
            focus()
            field().performKeyInput { pressKey(key = Key.Backspace) }
            waitForIdle()

            assertEquals(
                expected = BODY to TextRange(FILE_START, FILE_START + FILE.length),
                actual = buffer.text.toString() to buffer.selection
            )
        }

    @Test
    fun `a divider under the cursor is drawn, and bold italic text can be typed from its asterisks`() =
        runComposeUiTest {
            val buffer = show(body = DIVIDED)
            buffer.edit { selection = TextRange(index = 6) }
            focus()
            field().performTextInput(text = "x")
            waitForIdle()
            val drawn = buffer.text.toString() to buffer.selection

            buffer.edit {
                replace(start = 0, end = length, text = "***")
                selection = TextRange(index = length)
            }

            waitForIdle()
            field().performTextInput(text = "bold")

            assertEquals(
                expected = listOf(
                    DIVIDED to TextRange(start = 5, end = 8),
                    "***bold" to TextRange(index = 7)
                ),
                actual = listOf(drawn, buffer.text.toString() to buffer.selection)
            )
        }

    @Test
    fun `a missing file's menu does not cover its Locate button`() = runComposeUiTest {
        show(isMissing = true)

        val places =
            listOf(hasText(text = "Locate…"), hasContentDescription(value = "File options"))
                .map { onNode(matcher = it).fetchSemanticsNode().boundsInRoot }

        assertFalse(actual = places.first().overlaps(other = places.last()))
    }

    @Test
    fun `code has an edit button, and a file a menu that takes it out of the note`() =
        runComposeUiTest {
            show()
            onNode(matcher = hasContentDescription(value = "Edit code")).performClick()
            onNode(matcher = hasContentDescription(value = "File options")).performClick()
            onNode(matcher = hasText(text = "Remove from the note")).performClick()

            assertEquals(
                expected = listOf(
                    EditorIntent.OnPieceEdit(range = CODE_START until CODE_START + CODE.length),
                    EditorIntent.OnCardRemove(range = FILE_START until FILE_START + FILE.length)
                ),
                actual = sent.filterIsInstance<EditorIntent.Piece>()
            )
        }

    @Test
    fun `in Source the cursor goes into a file's text as any other`() = runComposeUiTest {
        val buffer = show(isSource = true)
        buffer.edit { selection = TextRange(index = FILE_START + 3) }
        waitForIdle()

        assertEquals(
            expected = TextRange(index = FILE_START + 3),
            actual = buffer.selection
        )
    }

    private fun ComposeUiTest.show(
        isSource: Boolean = false,
        isMissing: Boolean = false,
        body: String = BODY
    ): TextFieldState {
        val buffer = TextFieldState(initialText = body, initialSelection = TextRange(index = 0))

        val file = AttachmentView(
            embed = EmbedFinder().embeds(text = BODY).single(),
            kind = AttachmentKind.OTHER,
            path = RelativePath(value = NAME).takeUnless { isMissing }
        )

        setContent {
            NotekeaTheme(darkTheme = false) {
                EditorContent(
                    state = EditorState(
                        notePath = RelativePath(value = "Note.md"),
                        attachments = listOf(file),
                        isSourceMode = isSource
                    ),
                    buffer = buffer,
                    platformConventions = PreviewPlatformConventions.linux,
                    onIntent = { sent += it }
                )
            }
        }

        waitForIdle()
        return buffer
    }

    private fun ComposeUiTest.select(buffer: TextFieldState) {
        buffer.edit { selection = TextRange(index = FILE_START) }
        focus()
    }

    private fun ComposeUiTest.focus() {
        waitForIdle()
        field().performSemanticsAction(key = SemanticsActions.RequestFocus)
        waitForIdle()
    }

    /** The body's field: the note's title is the first text field of the editor. */
    private fun ComposeUiTest.field() = onAllNodes(matcher = hasSetTextAction())[1]

    private companion object {
        const val NAME = "menu.pdf"
        const val DIVIDED = "One\n\n---\n\n"
        const val FILE = "![[$NAME]]"
        const val CODE = "```kotlin\nval a = 1\n```"
        const val BODY = "Before\n$FILE\nAfter\n\n$CODE\n\nEnd"
        val FILE_START = BODY.indexOf(string = FILE)
        val CODE_START = BODY.indexOf(string = CODE)
    }
}
