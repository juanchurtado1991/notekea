package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.domain.TableAction
import app.notekea.editor.domain.TableEditing
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A table edited by cells: the text field is over one cell, the keys move between cells, the bar edits the table. */
@OptIn(ExperimentalTestApi::class)
class EditorTableCellsTest {
    private val buffer = TextFieldState(BODY, TextRange(0))

    private val actions = mutableListOf<TableAction>()

    @Test
    fun `a click on a drawn table's cell puts the cursor in it and the field shows the cell alone`() =
        runComposeUiTest {
            show()
            clickCell("Salt")
            assertEquals("Salt", fieldText())
            assertEquals("Salt", cursorCell())
            assertTrue(bar("Insert row below").fetchSemanticsNodes().isNotEmpty())
        }

    @Test
    fun `the bar is not shown while the cursor is out of the table`() = runComposeUiTest {
        show()
        assertTrue(bar("Insert row below").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `a pipe typed in a cell is escaped and the table stays whole`() = runComposeUiTest {
        show()
        clickCell("Salt")

        field().performTextInput("a|b")
        waitForIdle()

        assertTrue(buffer.text.contains("a\\|b"))

        assertEquals(
            BODY.lines().size,
            buffer.text.lines().size
        )
    }

    @Test
    fun `Tab goes to the next cell and, after the last one, asks for a new row`() = runComposeUiTest {
        show()
        clickCell("Salt")
        field().performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        assertEquals("1", cursorCell())
        field().performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        assertEquals(listOf(TableAction.NEXT_ROW), actions)
        assertTrue(buffer.text.contains("| Salt | 1 |\n|  |  |\n"))
    }

    @Test
    fun `Enter goes to the cell below and the arrows leave the table at its edges`() = runComposeUiTest {
        show()
        clickCell("Corn flour")

        field().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()

        assertEquals("Salt", cursorCell())

        field().performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()

        assertEquals(
            BODY.indexOf("After"),
            buffer.selection.start
        )
    }

    @Test
    fun `Backspace at a cell's start deletes nothing`() = runComposeUiTest {
        show()
        clickCell("Salt")

        buffer.edit { selection = TextRange(BODY.indexOf("Salt")) }
        waitForIdle()

        field().performKeyInput { pressKey(Key.Backspace) }
        waitForIdle()

        assertEquals(
            BODY,
            buffer.text.toString()
        )
    }

    @Test
    fun `Shift+Backspace at a cell's start and Shift+Delete at its end delete nothing`() = runComposeUiTest {
        show()
        clickCell("Salt")
        val salt = BODY.indexOf("Salt")

        listOf(
            salt to Key.Backspace,
            salt + "Salt".length to Key.Delete
        ).forEach { (cursor, key) ->
            buffer.edit { selection = TextRange(cursor) }
            waitForIdle()

            field().performKeyInput {
                withKeyDown(Key.ShiftLeft) { pressKey(key) }
            }

            waitForIdle()
        }

        assertEquals(
            BODY,
            buffer.text.toString()
        )
    }

    @Test
    fun `a button of the bar edits the table from the cursor's cell`() = runComposeUiTest {
        show()
        clickCell("Salt")
        bar(label = "Delete row")[0].performClick()
        waitForIdle()
        assertEquals(listOf(TableAction.DELETE_ROW), actions)
        assertTrue(!buffer.text.contains("Salt"))
    }

    @Test
    fun `a click over a drawn table, where its bar goes, puts the cursor in the table`() = runComposeUiTest {
        show()

        onNodeWithText(text = "Item ").performMouseInput {
            click(
                Offset(0f, BAND_ABOVE_HEADER_TEXT)
            )
        }

        waitForIdle()

        assertEquals("Item", cursorCell())
    }

    @Test
    fun `a click on another cell still lands in it after a paragraph is written above the table`() = runComposeUiTest {
        show()
        clickCell("Salt")

        val added = "A new paragraph.\n\n"
        val cursor = buffer.selection.start

        buffer.edit {
            replace(0, 0, added)
            selection = TextRange(cursor + added.length)
        }

        waitForIdle()
        clickCell("Corn flour")

        assertEquals("Corn flour", cursorCell())
    }

    private fun ComposeUiTest.show() {
        val editing = TableEditing()

        setContent {
            NotekeaTheme(false) {
                EditorContent(
                    EditorState(RelativePath(NOTE)),
                    buffer,
                    PreviewPlatformConventions.linux,
                    { intent ->
                        if (intent is EditorIntent.OnTableEdit) {
                            actions += intent.action
                            write(editing, intent.action)
                        }
                    }
                )
            }
        }
    }

    /** What the editor does with a table's action: the edit written into the note. */
    private fun write(editing: TableEditing, action: TableAction) {
        val edit = editing.edit(
            buffer.text.toString(),
            buffer.selection.end,
            action
        ) ?: return

        buffer.edit {
            replace(edit.start, edit.end, edit.replacement)
            selection = TextRange(edit.selectionStart, edit.selectionEnd)
        }
    }

    private fun ComposeUiTest.clickCell(text: String) {
        // The renderer draws a cell's text with the space that ends it.
        onNodeWithText(text = "$text ").performMouseInput { click() }
        waitForIdle()
    }

    private fun ComposeUiTest.bar(label: String) = onAllNodes(hasContentDescription(label))

    /** The body's field: the note's title is the first text field of the editor. */
    private fun ComposeUiTest.field() = onAllNodes(matcher = hasSetTextAction())[1]

    /** The text of the cell the cursor is in: what lies between the pipes around it. */
    private fun cursorCell(): String {
        val text = buffer.text.toString()
        val cursor = buffer.selection.start

        return text
            .substring(
                text.lastIndexOf(
                    char = '|',
                    startIndex = cursor - 1
                ) + 1,
                text.indexOf('|', cursor)
            ).trim()
    }

    /** The text the field lays out: its semantics' text is the note's, not what is shown of it. */
    private fun ComposeUiTest.fieldText(): String? {
        val layouts = mutableListOf<TextLayoutResult>()

        field()
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsActions.GetTextLayoutResult)
            ?.action
            ?.invoke(layouts)

        return layouts
            .firstOrNull()
            ?.layoutInput
            ?.text
            ?.text
    }

    companion object {
        private const val BAND_ABOVE_HEADER_TEXT = -30f
        private const val BODY =
            "# Arepas\n\n| Item | Qty |\n| :-- | --: |\n| Corn flour | 2 |\n| Salt | 1 |\n\nAfter the table.\n"
        private const val NOTE = "Recipes/Arepas.md"
    }
}
