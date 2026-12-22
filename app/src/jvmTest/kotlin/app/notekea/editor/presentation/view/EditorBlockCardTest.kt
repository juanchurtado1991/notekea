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
    fun `with the cursor in a file or in code it is drawn, and no text of it is shown`() = runComposeUiTest {
        val buffer = show()

        val counts = listOf(FILE_START, CODE_START + 5).map { cursor ->
            buffer.edit { selection = TextRange(cursor) }
            waitForIdle()

            listOf(NAME, "val a = 1").map {
                onAllNodes(hasText(it)).fetchSemanticsNodes().size
            }
        }

        assertEquals(
            listOf(listOf(1, 1), listOf(1, 1)),
            counts
        )
    }

    @Test
    fun `the arrows select a card whole and then leave it`() = runComposeUiTest {
        val buffer = show()
        buffer.edit { selection = TextRange(FILE_START - 1) }
        focus()

        val places = (1..2).map {
            field().performKeyInput { pressKey(Key.DirectionDown) }
            waitForIdle()
            buffer.selection
        }

        field().performKeyInput { pressKey(Key.DirectionUp) }
        waitForIdle()

        val file = TextRange(
            FILE_START,
            FILE_START + FILE.length
        )

        assertEquals(
            listOf(file, TextRange(file.end + 1), file),
            places + buffer.selection
        )
    }

    @Test
    fun `enter adds a line under a card, backspace takes it from the note, and typing does not touch it`() =
        runComposeUiTest {
            val buffer = show()
            select(buffer)
            field().performTextInput("x")
            val typed = buffer.text.toString()
            field().performKeyInput { pressKey(Key.Enter) }
            val added = buffer.text.toString() to buffer.selection
            select(buffer)
            field().performKeyInput { pressKey(Key.Backspace) }

            assertEquals(
                listOf(
                    BODY,
                    BODY.replace(FILE, "$FILE\n") to TextRange(FILE_START + FILE.length + 1),
                    EditorIntent.OnCardRemove(FILE_START until FILE_START + FILE.length)
                ),
                listOf(typed, added, sent.filterIsInstance<EditorIntent.Piece>().last())
            )
        }

    @Test
    fun `backspace in the text under a card selects it instead of joining them`() = runComposeUiTest {
        val buffer = show()
        buffer.edit { selection = TextRange(BODY.indexOf("After")) }
        focus()
        field().performKeyInput { pressKey(Key.Backspace) }
        waitForIdle()

        assertEquals(
            BODY to TextRange(FILE_START, FILE_START + FILE.length),
            buffer.text.toString() to buffer.selection
        )
    }

    @Test
    fun `a divider under the cursor is drawn, and bold italic text can be typed from its asterisks`() =
        runComposeUiTest {
            val buffer = show(body = DIVIDED)
            buffer.edit { selection = TextRange(6) }
            focus()
            field().performTextInput("x")
            waitForIdle()
            val drawn = buffer.text.toString() to buffer.selection

            buffer.edit {
                replace(0, length, "***")
                selection = TextRange(length)
            }

            waitForIdle()
            field().performTextInput("bold")

            assertEquals(
                listOf(
                    DIVIDED to TextRange(5, 8),
                    "***bold" to TextRange(7)
                ),
                listOf(drawn, buffer.text.toString() to buffer.selection)
            )
        }

    @Test
    fun `a missing file's menu does not cover its Locate button`() = runComposeUiTest {
        show(isMissing = true)

        val places = listOf(hasText("Locate…"), hasContentDescription("File options"))
            .map { onNode(it).fetchSemanticsNode().boundsInRoot }

        assertFalse(places.first().overlaps(places.last()))
    }

    @Test
    fun `code has an edit button, and a file a menu that takes it out of the note`() = runComposeUiTest {
        show()
        onNode(hasContentDescription("Edit code")).performClick()
        onNode(hasContentDescription("File options")).performClick()
        onNode(hasText("Remove from the note")).performClick()

        assertEquals(
            listOf(
                EditorIntent.OnPieceEdit(CODE_START until CODE_START + CODE.length),
                EditorIntent.OnCardRemove(FILE_START until FILE_START + FILE.length)
            ),
            sent.filterIsInstance<EditorIntent.Piece>()
        )
    }

    @Test
    fun `in Source the cursor goes into a file's text as any other`() = runComposeUiTest {
        val buffer = show(true)
        buffer.edit { selection = TextRange(FILE_START + 3) }
        waitForIdle()

        assertEquals(
            TextRange(FILE_START + 3),
            buffer.selection
        )
    }

    private fun ComposeUiTest.show(
        isSource: Boolean = false,
        isMissing: Boolean = false,
        body: String = BODY
    ): TextFieldState {
        val buffer = TextFieldState(body, TextRange(0))

        val file = AttachmentView(
            EmbedFinder().embeds(BODY).single(),
            AttachmentKind.OTHER,
            RelativePath(value = NAME).takeUnless { isMissing }
        )

        setContent {
            NotekeaTheme(false) {
                EditorContent(
                    EditorState(
                        RelativePath("Note.md"),
                        attachments = listOf(file),
                        isSourceMode = isSource
                    ),
                    buffer,
                    PreviewPlatformConventions.linux,
                    { sent += it }
                )
            }
        }

        waitForIdle()
        return buffer
    }

    private fun ComposeUiTest.select(buffer: TextFieldState) {
        buffer.edit { selection = TextRange(FILE_START) }
        focus()
    }

    private fun ComposeUiTest.focus() {
        waitForIdle()
        field().performSemanticsAction(SemanticsActions.RequestFocus)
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
        val FILE_START = BODY.indexOf(FILE)
        val CODE_START = BODY.indexOf(CODE)
    }
}
