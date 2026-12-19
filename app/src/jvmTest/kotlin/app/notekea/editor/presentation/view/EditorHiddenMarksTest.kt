package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.domain.ListEditing
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals

/** The text field shows the block the cursor is in without its marks, all of them in Source, and its keys mind them. */
@OptIn(ExperimentalTestApi::class)
class EditorHiddenMarksTest {
    @Test
    fun `the field hides the marks of every line of the block`() = runComposeUiTest {
        show(isSource = false)

        assertEquals(
            expected = "Made with corn flour\nand water, see the dough\n",
            actual = fieldText()
        )
    }

    // The developer's finding of 2026-12-18: the text turned to Markdown as the cursor passed over it.
    @Test
    fun `the cursor's line shows no mark either`() = runComposeUiTest {
        show(isSource = false)
        focus()

        assertEquals(
            expected = "Made with corn flour\nand water, see the dough\n",
            actual = fieldText()
        )
    }

    @Test
    fun `typing at a bold's end goes on in bold, and the right arrow there leaves it`() =
        runComposeUiTest {
            val buffer = show(isSource = false, text = "a **bold**", cursor = 8)
            focus()
            field().performTextInput(text = "er")
            val inside = buffer.text.toString()
            field().performKeyInput { pressKey(key = Key.DirectionRight) }
            field().performTextInput(text = " not")

            assertEquals(
                expected = listOf("a **bolder**", "a **bolder** not"),
                actual = listOf(inside, buffer.text.toString())
            )
        }

    @Test
    fun `backspace takes a bold's letters one by one and its marks with the last`() =
        runComposeUiTest {
            val buffer = show(isSource = false, text = "a **bo**", cursor = 6)
            focus()
            field().performKeyInput { pressKey(key = Key.Backspace) }
            val one = buffer.text.toString()
            field().performKeyInput { pressKey(key = Key.Backspace) }

            assertEquals(
                expected = listOf("a **b**", "a "),
                actual = listOf(one, buffer.text.toString())
            )
        }

    @Test
    fun `backspace at a line's start removes what the line is, and a quote's line joins the one above`() {
        val cases = listOf(
            "# Title" to 2,
            "- one" to 2,
            "  - [ ] one" to 8,
            "> one" to 2,
            "> one\n> two" to 8,
            "> [!tip] one" to 9,
            "> - one" to 4
        )

        assertEquals(
            expected = listOf(
                "Title",
                "one",
                "  one",
                "one",
                "> onetwo",
                "> one",
                "> one"
            ),
            actual = cases.map { (text, cursor) -> pressed(text, cursor, Key.Backspace) }
        )
    }

    @Test
    fun `enter inside a bold ends it and goes on with it under, and at its end writes plain text`() {
        assertEquals(
            expected = listOf("**bo**\n**ld**", "- **bo**\n- **ld**", "**bold**\n", "\n# Title"),
            actual = listOf(
                pressed("**bold**", 4, Key.Enter),
                pressed("- **bold**", 6, Key.Enter),
                pressed("**bold**", 6, Key.Enter),
                pressed("# Title", 2, Key.Enter)
            )
        )
    }

    @Test
    fun `enter at the end of a fence asks for its block, and in Source it only breaks the line`() {
        val asked = listOf(false, true).map { isSource ->
            val intents = mutableListOf<EditorIntent>()

            runComposeUiTest {
                show(isSource = isSource, text = "One\n\n", cursor = 5, intents = intents)
                focus()
                "```kotlin".forEach { field().performTextInput(text = it.toString()) }
                field().performKeyInput { pressKey(key = Key.Enter) }
            }

            intents.count { it == EditorIntent.OnLineComplete }
        }

        assertEquals(
            expected = listOf(1, 0),
            actual = asked
        )
    }

    @Test
    fun `the left arrow at a line's start goes to the end of the line above`() = runComposeUiTest {
        val buffer = show(isSource = false, text = "one\n- two", cursor = 6)
        focus()
        field().performKeyInput { pressKey(key = Key.DirectionLeft) }
        assertEquals(expected = TextRange(index = 3), actual = buffer.selection)
    }

    @Test
    fun `Source shows the whole note as written`() = runComposeUiTest {
        show(isSource = true)
        assertEquals(expected = BODY, actual = fieldText())
    }

    /** The note's text after [key] with the cursor at [cursor] of [text]. */
    private fun pressed(text: String, cursor: Int, key: Key): String {
        var result = ""

        runComposeUiTest {
            val buffer = show(isSource = false, text = text, cursor = cursor)
            focus()
            field().performKeyInput { pressKey(key = key) }
            result = buffer.text.toString()
        }

        return result
    }

    private fun ComposeUiTest.focus() {
        field().performSemanticsAction(key = SemanticsActions.RequestFocus)
        waitForIdle()
    }

    private fun ComposeUiTest.show(
        isSource: Boolean,
        text: String = BODY,
        cursor: Int = BODY.indexOf(string = "Made"),
        intents: MutableList<EditorIntent> = mutableListOf()
    ): TextFieldState {
        val buffer = TextFieldState(
            initialText = text,
            initialSelection = TextRange(index = cursor)
        )

        fun onIntent(intent: EditorIntent) {
            intents += intent
            if (intent is EditorIntent.OnListKey) buffer.apply(key = intent)
        }

        setContent {
            NotekeaTheme(darkTheme = false) {
                EditorContent(
                    state = EditorState(
                        notePath = RelativePath(value = NOTE),
                        isSourceMode = isSource
                    ),
                    buffer = buffer,
                    platformConventions = PreviewPlatformConventions.linux,
                    onIntent = { onIntent(it) }
                )
            }
        }

        return buffer
    }

    /** What the view model does with a list's key. */
    private fun TextFieldState.apply(key: EditorIntent.OnListKey) {
        val edit = ListEditing().edit(
            text = text.toString(),
            selectionStart = selection.start,
            selectionEnd = selection.end,
            action = key.action
        ) ?: return

        edit {
            replace(start = edit.start, end = edit.end, text = edit.replacement)
            selection = TextRange(start = edit.selectionStart, end = edit.selectionEnd)
        }
    }

    /** The body's field: the note's title is the first text field of the editor. */
    private fun ComposeUiTest.field() = onAllNodes(matcher = hasSetTextAction())[1]

    /** The text the field lays out: its semantics' text is the note's, not what is shown of it. */
    private fun ComposeUiTest.fieldText(): String? {
        val layouts = mutableListOf<TextLayoutResult>()

        field()
            .fetchSemanticsNode()
            .config
            .getOrNull(key = SemanticsActions.GetTextLayoutResult)
            ?.action
            ?.invoke(layouts)

        return layouts.firstOrNull()?.layoutInput?.text?.text
    }

    companion object {
        private const val BODY =
            "# Arepas\n\nMade with **corn flour**\nand *water*, see [[Recipes/Masa|the dough]]\n\n- one\n"
        private const val NOTE = "Recipes/Arepas.md"
    }
}
