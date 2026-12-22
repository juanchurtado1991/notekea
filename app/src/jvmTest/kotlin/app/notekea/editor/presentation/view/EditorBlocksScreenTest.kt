package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerKeyboardModifiers
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.use
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The editor's page is a list of the note's blocks, and only the cursor's block is a text field: clicks, keys and
 * drags move the cursor and the selection from one block to another as if the note were one text. Rendered headless
 * on the AWT event thread; positions are those of a 900 × 600 px window.
 */
@OptIn(InternalComposeUiApi::class)
class EditorBlocksScreenTest {
    private var frame = 0L

    @Test
    fun `a click on a drawn block puts the cursor in it, and a shift click selects up to another`() {
        val buffer = buffer(0)

        render(buffer) { scene, _ ->
            click(scene, REST_LINE)

            assertTrue(
                buffer.selection.collapsed && buffer.selection.end in rangeOf(REST),
                "The cursor is at ${buffer.selection}"
            )

            val anchor = buffer.selection.start

            click(scene, SERVE_LINE, true)

            assertEquals(anchor, buffer.selection.start)

            assertTrue(
                buffer.selection.end in rangeOf(SERVE),
                "The selection is ${buffer.selection}"
            )
        }
    }

    @Test
    fun `the arrows cross from one block to the next and back`() {
        val mix = BODY.indexOf(MIX)
        val buffer = buffer(mix + MIX.length)

        render(buffer) { scene, focus ->
            focus.requestFocus()
            settle(scene)

            // The block keeps the blank line after it: one arrow to it, another out of the block.
            listOf(Key.DirectionRight, Key.DirectionRight).forEach {
                press(scene, it)
            }

            assertEquals(
                TextRange(BODY.indexOf(REST)),
                buffer.selection
            )

            press(scene, Key.DirectionLeft)

            assertEquals(
                TextRange(BODY.indexOf(string = REST) - 1),
                buffer.selection
            )

            press(scene, Key.DirectionDown)

            assertEquals(
                TextRange(BODY.indexOf(REST)),
                buffer.selection
            )

            press(scene, Key.DirectionUp)

            assertEquals(
                TextRange(BODY.indexOf(string = REST) - 1),
                buffer.selection
            )

            press(scene, Key.DirectionDown, true)

            assertEquals(
                TextRange(
                    BODY.indexOf(string = REST) - 1,
                    BODY.indexOf(REST)
                ),
                buffer.selection
            )
        }
    }

    @Test
    fun `backspace at a block's start and delete at its end join it with its neighbour`() {
        val rest = BODY.indexOf(REST)
        val buffer = buffer(rest)

        render(buffer) { scene, focus ->
            focus.requestFocus()
            settle(scene)

            press(scene, Key.Backspace)

            assertEquals(
                BODY.replace("\n\n$REST", "\n$REST"),
                buffer.text.toString()
            )

            assertEquals(
                TextRange(rest - 1),
                buffer.selection
            )

            // The heading's block ends before its blank line's break, which Delete takes.
            buffer.edit { selection = TextRange("# Arepas\n".length) }
            settle(scene)

            press(scene, Key.Delete)

            assertTrue(
                buffer.text.startsWith("# Arepas\n$MIX"),
                "The text is ${buffer.text}"
            )
        }
    }

    @Test
    fun `a selection dragged out of the text goes on over the blocks below`() {
        val buffer = buffer(0)

        render(buffer) { scene, _ ->
            listOf(
                PointerEventType.Move to HEADING_LINE,
                PointerEventType.Press to HEADING_LINE,
                PointerEventType.Move to HEADING_LINE.copy(HEADING_LINE.x + DRAG_START_PX),
                PointerEventType.Move to MIX_LINE,
                PointerEventType.Move to REST_LINE
            ).forEach { (type, position) ->
                scene.sendPointerEvent(type, position)
                settle(scene)
            }

            scene.sendPointerEvent(PointerEventType.Release, REST_LINE)

            settle(scene)

            assertTrue(
                buffer.selection.start in rangeOf("# Arepas") &&
                    buffer.selection.end in rangeOf(REST),
                "The selection is ${buffer.selection}"
            )
        }
    }

    @Test
    fun `the keyboard reaches a cursor whose block is far below what the page shows`() {
        val long = List(size = LONG_BLOCKS) { "Paragraph $it." }.joinToString("\n\n")
        val buffer = TextFieldState(long)

        render(buffer) { scene, focus ->
            focus.requestFocus()
            settle(scene)

            press(scene, Key.Backspace)

            assertEquals(
                long.dropLast(1),
                buffer.text.toString()
            )
        }
    }

    private fun buffer(cursor: Int) = TextFieldState(
        BODY,
        TextRange(cursor)
    )

    private fun rangeOf(part: String): IntRange = BODY.indexOf(string = part).let {
        it..it + part.length
    }

    private fun render(
        buffer: TextFieldState,
        actions: (ImageComposeScene, FocusRequester) -> Unit
    ) {
        val focus = FocusRequester()

        UiThread.run {
            ImageComposeScene(width = WINDOW_WIDTH, height = WINDOW_HEIGHT) {
                NotekeaTheme(false) {
                    EditorContent(
                        EditorState(RelativePath(NOTE)),
                        buffer,
                        PreviewPlatformConventions.linux,
                        {},
                        textFocusRequester = focus
                    )
                }
            }.use { scene ->
                settle(scene)
                actions(scene, focus)
            }
        }
    }

    private fun click(scene: ImageComposeScene, position: Offset, isShiftPressed: Boolean = false) {
        listOf(PointerEventType.Move, PointerEventType.Press, PointerEventType.Release).forEach {
            scene.sendPointerEvent(
                it,
                position,
                keyboardModifiers = PointerKeyboardModifiers(isShiftPressed = isShiftPressed)
            )
        }

        settle(scene)
    }

    private fun press(scene: ImageComposeScene, key: Key, isShiftPressed: Boolean = false) {
        listOf(KeyEventType.KeyDown, KeyEventType.KeyUp).forEach {
            scene.sendKeyEvent(
                KeyEvent(key, it, isShiftPressed = isShiftPressed)
            )
        }

        settle(scene)
    }

    private fun settle(scene: ImageComposeScene) {
        repeat(SETTLE_FRAMES) {
            frame += FRAME_NANOS
            scene.render(frame)
        }
    }

    companion object {
        private const val MIX = "Mix the corn flour."
        private const val REST = "Rest the dough."
        private const val SERVE = "Serve hot."
        private const val BODY = "# Arepas\n\n$MIX\n\n$REST\n\n$SERVE"
        private const val DRAG_START_PX = 30f
        private const val FRAME_NANOS = 160_000_000L
        private const val LONG_BLOCKS = 200

        // Not the heading's name: a first heading that repeats the title hides once the cursor leaves it.
        private const val NOTE = "Recipes/Breakfast.md"
        private const val SETTLE_FRAMES = 4
        private const val WINDOW_HEIGHT = 600
        private const val WINDOW_WIDTH = 900
        private val HEADING_LINE = Offset(140f, 148f)
        private val MIX_LINE = Offset(140f, 210f)
        private val REST_LINE = Offset(140f, 264f)
        private val SERVE_LINE = Offset(140f, 318f)
    }
}
