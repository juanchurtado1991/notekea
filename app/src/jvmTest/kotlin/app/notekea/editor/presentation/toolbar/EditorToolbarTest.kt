package app.notekea.editor.presentation.toolbar

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.click
import app.notekea.core.presentation.clickDescription
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.ctrlKeyDown
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.keyDown
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.LineStyle
import app.notekea.editor.domain.ListAction
import app.notekea.editor.domain.ListEditing
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.toolbar.ToolbarSpots.BOLD
import app.notekea.editor.presentation.toolbar.ToolbarSpots.BOLD_SPOT
import app.notekea.editor.presentation.toolbar.ToolbarSpots.CALLOUT
import app.notekea.editor.presentation.toolbar.ToolbarSpots.CHECKLIST
import app.notekea.editor.presentation.toolbar.ToolbarSpots.CODE_BLOCK
import app.notekea.editor.presentation.toolbar.ToolbarSpots.FIND
import app.notekea.editor.presentation.toolbar.ToolbarSpots.FOLDED
import app.notekea.editor.presentation.toolbar.ToolbarSpots.FOUR_BY_THREE
import app.notekea.editor.presentation.toolbar.ToolbarSpots.HEADING
import app.notekea.editor.presentation.toolbar.ToolbarSpots.KOTLIN
import app.notekea.editor.presentation.toolbar.ToolbarSpots.MEDIUM_HEADING
import app.notekea.editor.presentation.toolbar.ToolbarSpots.MORE
import app.notekea.editor.presentation.toolbar.ToolbarSpots.NOTE_LINK
import app.notekea.editor.presentation.toolbar.ToolbarSpots.SOURCE
import app.notekea.editor.presentation.toolbar.ToolbarSpots.TABLE_ROW
import app.notekea.editor.presentation.toolbar.ToolbarSpots.TAG
import app.notekea.editor.presentation.toolbar.ToolbarSpots.TEMPLATE
import app.notekea.editor.presentation.toolbar.ToolbarSpots.TEXT
import app.notekea.editor.presentation.toolbar.ToolbarSpots.THIRD_STEP
import app.notekea.editor.presentation.toolbar.ToolbarSpots.TIP
import app.notekea.editor.presentation.toolbar.ToolbarSpots.TOOLBAR_GAP
import app.notekea.editor.presentation.view.EditorContent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The editor toolbar, rendered headless on the AWT event thread and clicked where a person would:
 * buttons ask for their formatting, menus offer their choices, the tabs switch modes, and the toolbar stays in reach
 * when the note is scrolled. The click positions are those of a 1200 × 900 px window at 1.5 density.
 */
class EditorToolbarTest {
    private val clock = SceneClock(frameNanos = SceneClock.MENU_FRAME_NANOS)

    @Test
    fun `buttons format, link to a note and insert template ask to choose one, Source and the tabs switch modes`() {
        val intents = clickAll(
            listOf(
                BOLD,
                NOTE_LINK,
                CHECKLIST,
                TEMPLATE,
                SOURCE,
                FIND
            )
        )

        assertEquals(
            listOf(
                EditorIntent.OnFormat(FormatAction.Wrap(MarkdownSyntax.BOLD, "bold text")),
                EditorIntent.OnNoteLinkRequest,
                EditorIntent.OnFormat(FormatAction.Line(LineStyle.Checklist, "To do")),
                EditorIntent.OnTemplateRequest,
                EditorIntent.OnSourceModeToggle,
                EditorIntent.OnFindOpen
            ),
            intents
        )
    }

    @Test
    fun `code block writes the chosen language, and the table picked on the grid has that size`() {
        val intents = clickAll(
            listOf(MORE, CODE_BLOCK, KOTLIN, MORE, TABLE_ROW, FOUR_BY_THREE)
        )

        assertEquals(
            listOf<EditorIntent>(
                EditorIntent.OnPieceAdd(
                    PieceContent.Code("kotlin", "")
                ),
                EditorIntent.OnFormat(
                    FormatAction.Table(
                        listOf("Column 1", "Column 2", "Column 3", "Column 4"),
                        3,
                        "Text"
                    )
                )
            ),
            intents
        )
    }

    @Test
    fun `More writes the formats of words that have no button, and a query to change in its dialog`() {
        val rows = listOf("Strikethrough", "Highlight", "Inline code", "Query", "Embed a note")

        assertEquals(
            listOf(
                EditorIntent.OnFormat(
                    FormatAction.Wrap(MarkdownSyntax.STRIKETHROUGH, "crossed out text")
                ),
                EditorIntent.OnFormat(
                    FormatAction.Wrap(MarkdownSyntax.HIGHLIGHT, "highlighted text")
                ),
                EditorIntent.OnFormat(FormatAction.Wrap(MarkdownSyntax.INLINE_CODE, "code")),
                EditorIntent.OnPieceAdd(
                    PieceContent.Query(FormatActions.QUERY_TEXT)
                ),
                EditorIntent.OnNoteEmbedRequest
            ),
            clickAll(
                rows.flatMap { listOf(MORE, ToolbarSpot.Row(it)) }
            )
        )
    }

    @Test
    fun `menus write a heading and a folded callout of the chosen type, and tag asks for the tag picker`() {
        val intents = clickAll(
            listOf(
                HEADING,
                MEDIUM_HEADING,
                TAG,
                MORE,
                CALLOUT,
                FOLDED,
                TIP
            )
        )

        assertEquals(
            listOf<EditorIntent>(
                EditorIntent.OnFormat(
                    FormatAction.Line(LineStyle.Heading(2), "Heading")
                ),
                EditorIntent.OnTagRequest,
                EditorIntent.OnFormat(
                    FormatAction.Callout(
                        "tip",
                        "Tip",
                        "Write here",
                        true
                    )
                )
            ),
            intents
        )
    }

    @Test
    fun `formatting shortcuts work in the text`() {
        val intents = mutableListOf<EditorIntent>()

        scene(
            intents
        ) { scene ->
            click(scene, ToolbarSpot.At(TEXT))

            listOf(Key.B, Key.I, Key.K).forEach { key ->
                scene.sendKeyEvent(ctrlKeyDown(key))
            }

            scene.sendKeyEvent(
                ctrlKeyDown(Key.K, true)
            )
        }

        assertEquals(
            listOf(
                EditorIntent.OnFormat(FormatAction.Wrap(MarkdownSyntax.BOLD, "bold text")),
                EditorIntent.OnFormat(FormatAction.Wrap(MarkdownSyntax.ITALIC, "italic text")),
                EditorIntent.OnNoteLinkRequest,
                EditorIntent.OnPieceAdd(FormatActions.NEW_WEB_LINK)
            ),
            intents.filterNot { it == EditorIntent.OnFocusLost }
        )
    }

    @Test
    fun `the toolbar stays at the top of a scrolled note, where its buttons still work`() {
        val intents = mutableListOf<EditorIntent>()

        scene(
            intents
        ) { scene ->
            scene.sendPointerEvent(
                PointerEventType.Scroll,
                TEXT,
                Offset(0f, SCROLL_TICKS)
            )

            clock.settle(scene)

            click(
                scene,
                ToolbarSpot.At(BOLD_SPOT.copy(y = STUCK_BUTTON_Y))
            )
        }

        assertEquals(
            listOf<EditorIntent>(
                EditorIntent.OnFormat(FormatAction.Wrap(MarkdownSyntax.BOLD, "bold text"))
            ),
            intents
        )
    }

    @Test
    fun `mouse-selected lines stay selected for a button, a menu and Source, which leave the keyboard in the text`() {
        val intents = mutableListOf<EditorIntent>()
        val buffer = TextFieldState(BODY)
        val selections = mutableListOf<String>()

        scene(intents, buffer) { scene ->
            drag(
                scene,
                TEXT.copy(TEXT_LEFT),
                THIRD_STEP
            )

            click(scene, CHECKLIST)

            selections += buffer.text.substring(buffer.selection.min..<buffer.selection.max)

            click(scene, MORE)

            selections += buffer.text.substring(buffer.selection.min..<buffer.selection.max)

            click(scene, TOOLBAR_GAP)

            click(scene, SOURCE)
        }

        assertEquals(
            listOf(
                "Step 1 of the recipe.\nStep 2 of the recipe.\nStep ",
                "Step 1 of the recipe.\nStep 2 of the recipe.\nStep "
            ),
            selections
        )

        assertEquals(
            listOf<EditorIntent>(
                EditorIntent.OnFormat(FormatAction.Line(LineStyle.Checklist, "To do")),
                EditorIntent.OnSourceModeToggle
            ),
            intents
        )
    }

    @Test
    fun `clicking in the text does not scroll the note, so the toolbar stays where it was`() {
        val intents = mutableListOf<EditorIntent>()

        scene(
            intents
        ) { scene ->
            click(scene, ToolbarSpot.At(THIRD_STEP))
            click(scene, ToolbarSpot.At(BOLD_SPOT))
        }

        assertEquals(
            listOf<EditorIntent>(
                EditorIntent.OnFormat(FormatAction.Wrap(MarkdownSyntax.BOLD, "bold text"))
            ),
            intents
        )
    }

    @Test
    fun `enter, tab and backspace in a list item edit the list`() {
        val intents = mutableListOf<EditorIntent>()
        val buffer = TextFieldState("# Ingredients\n\n- Flour\n- Salt")
        var expected = emptyList<EditorIntent>()

        scene(intents, buffer) { scene ->
            click(
                scene,
                ToolbarSpot.At(TEXT.copy(LINE_END_X))
            )

            // The scene only records the intents, so every key is pressed over this same text.
            val cursor = buffer.selection.end

            expected = listOf(ListAction.NEW_ITEM, ListAction.INDENT, ListAction.OUTDENT).map {
                EditorIntent.OnListKey(ListEditing().edit(buffer.text.toString(), cursor, cursor, it)!!)
            }

            listOf(Key.Enter, Key.Tab).forEach { scene.sendKeyEvent(keyDown(it)) }

            scene.sendKeyEvent(
                keyDown(Key.Tab, true)
            )

            scene.sendKeyEvent(keyDown(Key.Backspace))
        }

        assertEquals(expected, intents)
    }

    private fun drag(scene: ImageComposeScene, from: Offset, to: Offset) {
        scene.sendPointerEvent(PointerEventType.Move, from)
        scene.sendPointerEvent(PointerEventType.Press, from)
        clock.settle(scene)
        scene.sendPointerEvent(PointerEventType.Move, to)
        clock.settle(scene)
        scene.sendPointerEvent(PointerEventType.Release, to)
        clock.settle(scene)
    }

    private fun clickAll(positions: List<ToolbarSpot>): List<EditorIntent> {
        val intents = mutableListOf<EditorIntent>()

        scene(
            intents
        ) { scene ->
            positions.forEach { click(scene, it) }
        }

        return intents
    }

    private fun scene(
        intents: MutableList<EditorIntent>,
        buffer: TextFieldState = TextFieldState(BODY),
        actions: (ImageComposeScene) -> Unit
    ) {
        UiThread.run {
            ImageComposeScene(
                width = WINDOW_WIDTH,
                height = WINDOW_HEIGHT,
                density = Density(DENSITY)
            ) {
                NotekeaTheme(false) {
                    EditorContent(
                        EditorState(RelativePath(NOTE)),
                        buffer,
                        PreviewPlatformConventions.linux,
                        { intents += it }
                    )
                }
            }.use { scene ->
                clock.settle(scene)
                actions(scene)
            }
        }

        // Closing the scene takes the keyboard from the text; only what happened before matters.
        if (intents.lastOrNull() == EditorIntent.OnFocusLost) {
            intents.removeAt(intents.lastIndex)
        }
    }

    private fun click(scene: ImageComposeScene, spot: ToolbarSpot) {
        val next = { clock.settle(scene) }

        when (spot) {
            is ToolbarSpot.Button -> scene.clickDescription(spot.label, next)
            is ToolbarSpot.Row -> scene.clickText(spot.text, frames = next)
            is ToolbarSpot.At -> scene.click(spot.position, next)
        }
    }

    companion object {
        private const val DENSITY = 1.5f

        // Not the first heading's name, which would hide while the cursor is elsewhere.
        private const val NOTE = "Recipes/Breakfast.md"
        private const val SCROLL_TICKS = 20f
        private const val STUCK_BUTTON_Y = 42f
        private const val WINDOW_HEIGHT = 900
        private const val WINDOW_WIDTH = 1200
        private val BODY = "# Arepas\n\n" + (1..40).joinToString("") { "Step $it of the recipe.\n" }
        private const val LINE_END_X = 700f
        private const val TEXT_LEFT = 78f
    }
}
