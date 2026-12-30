package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.ui.SceneClock
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.click
import app.notekea.core.ui.headlessScene
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class EditorTaskCheckboxTest {
    @Test
    fun `a task's checkbox in a block the cursor is not in toggles that task`() = runComposeUiTest {
        val toggles = mutableListOf<Int>()

        setContent {
            NotekeaTheme(false) {
                EditorContent(
                    EditorState(RelativePath(NOTE)),
                    TextFieldState(DRAWN_BODY, TextRange(0)),
                    PreviewPlatformConventions.linux,
                    {
                        if (it is EditorIntent.OnTaskToggle) toggles += it.stateIndex
                    }
                )
            }
        }

        val boxes = onAllNodes(hasContentDescription("Task"))

        assertEquals(
            listOf("not checked", "checked", "not checked", "checked"),
            boxes.fetchSemanticsNodes().map {
                it.config.getOrNull(SemanticsProperties.StateDescription)
            }
        )

        repeat(DRAWN_TASKS.size) { boxes[it].performClick() }

        assertEquals(
            DRAWN_TASKS.map {
                DRAWN_BODY.indexOf(string = it) + 1
            },
            toggles
        )
    }

    @Test
    fun `a checked task's box and text stand where an empty one's do, drawn and in the field`() = runComposeUiTest {
        val buffer = TextFieldState(BESIDE, TextRange(0))
        showEditor(buffer)

        val places = listOf(0, BESIDE.indexOf("Buy")).map { cursor ->
            runOnIdle { buffer.edit { selection = TextRange(cursor) } }
            field().requestFocus()
            waitForIdle()

            onAllNodes(hasContentDescription("Task")).fetchSemanticsNodes().map { it.boundsInRoot.left } to textStarts()
        }

        places.forEach { (boxes, texts) ->
            assertEquals(listOf(2, 2), listOf(boxes.size, texts.size))
            assertEquals(listOf(1, 1), listOf(boxes.distinct().size, texts.distinct().size), "$boxes $texts")
        }
    }

    private fun ComposeUiTest.textStarts(): List<Float> = onAllNodes(hasText("Buy flour", substring = true))
        .fetchSemanticsNodes()
        .flatMap { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            node.config
                .getOrNull(SemanticsActions.GetTextLayoutResult)
                ?.action
                ?.invoke(layouts)
            val layout = layouts.firstOrNull() ?: return@flatMap emptyList()
            val left = node.boundsInRoot.left

            Regex("Buy")
                .findAll(layout.layoutInput.text)
                .map { left + layout.getHorizontalPosition(it.range.first, true) }
                .toList()
        }

    @Test
    fun `a drawn task's checkbox is at the middle of its text's line`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                EditorContent(
                    EditorState(RelativePath(NOTE)),
                    TextFieldState("# Tasks\n\n- [ ] Buy flour\n", TextRange(0)),
                    PreviewPlatformConventions.linux,
                    {}
                )
            }
        }

        val box = onAllNodes(matcher = hasContentDescription("Task"))[0]
            .fetchSemanticsNode()
            .boundsInRoot

        val text = onNode(hasText(text = "Buy flour", substring = true) and !hasSetTextAction())
            .fetchSemanticsNode()
            .boundsInRoot

        assertEquals(text.center.y, box.center.y, 1.5f)
    }

    @Test
    fun `a checkbox of the lines the cursor is in toggles its task and leaves the cursor in the text`() =
        runComposeUiTest {
            val toggles = mutableListOf<Int>()

            setContent {
                NotekeaTheme(false) {
                    EditorContent(
                        EditorState(RelativePath(NOTE)),
                        TextFieldState(BODY, TextRange(BODY.indexOf("Buy"))),
                        PreviewPlatformConventions.linux,
                        {
                            if (it is EditorIntent.OnTaskToggle) toggles += it.stateIndex
                        }
                    )
                }
            }

            // Focusing the box instead would hide the line's marks and move the box before the click ends.
            onAllNodes(matcher = hasSetTextAction())[1].requestFocus()
            onAllNodes(matcher = hasSetTextAction())[1].assertIsFocused()

            onAllNodes(matcher = hasContentDescription("Task"))[0].performClick()

            assertEquals(listOf(BODY.indexOf(string = "[ ] Buy flour") + 1), toggles)

            onAllNodes(matcher = hasSetTextAction())[1].assertIsFocused()
        }

    @Test
    fun `clicking a task's checkbox in edit mode toggles that task, clicking its text does not`() {
        val toggles = mutableListOf<EditorIntent.OnTaskToggle>()

        UiThread.run {
            headlessScene(
                width = WINDOW_WIDTH,
                height = WINDOW_HEIGHT,
                density = Density(DENSITY)
            ) {
                NotekeaTheme(false) {
                    EditorContent(
                        EditorState(RelativePath(NOTE)),
                        TextFieldState(BODY),
                        PreviewPlatformConventions.linux,
                        {
                            if (it is EditorIntent.OnTaskToggle) toggles += it
                        }
                    )
                }
            }.use { scene ->
                // The checkboxes follow the text's layout, which exists from the second frame.
                val clock = SceneClock(3)
                clock.settle(scene)

                listOf(FLOUR_CHECKBOX, FLOUR_TEXT).forEach { position ->
                    scene.click(position) { clock.render(scene) }
                }
            }
        }

        assertEquals(listOf(EditorIntent.OnTaskToggle(BODY.indexOf(string = "[ ] Buy flour") + 1)), toggles)
    }

    companion object {
        const val BESIDE = "Intro\n\n- [ ] Buy flour\n- [x] Buy flour\n\nEnd"
        private val DRAWN_TASKS = listOf("[ ] Buy flour", "[X] Soak the beans", "[ ] Call the baker", "[x] Pay")
        private const val DRAWN_BODY = "# Groceries\n\n- [ ] Buy flour\n- [X] Soak the beans\n\n## Later\n\nSoon.\n\n" +
            "> [!todo] To do\n> - [ ] Call the baker\n\n1. [x] Pay\n"
        private const val BODY = "# Groceries\n\n- [ ] Buy flour\n- [x] Soak the beans\n"
        private const val DENSITY = 1.5f

        private const val NOTE = "Projects/Shopping.md"
        private const val WINDOW_HEIGHT = 520
        private const val WINDOW_WIDTH = 900
        private val FLOUR_CHECKBOX = Offset(61f, 353f)
        private val FLOUR_TEXT = Offset(160f, 353f)
    }
}
