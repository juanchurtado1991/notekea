package app.notekea.editor.presentation.outline

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.view.EditorContent
import app.notekea.editor.presentation.view.EditorPaneTools
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The outline beside the note (design 3, 2026-12-18): in the page's right margin of a wide pane, where a click or
 * Enter goes to a heading and Esc gives the keyboard back; a button on the toolbar of a narrow pane, which a click or
 * the shortcut's request opens; nothing for a note without headings.
 */
@OptIn(ExperimentalTestApi::class)
class OutlineScreenTest {
    private val intents = mutableListOf<EditorIntent>()
    private val focus = OutlineFocus()
    private lateinit var scope: CoroutineScope

    private fun ComposeUiTest.showNote(width: Int, body: String = BODY) = setContent {
        scope = rememberCoroutineScope()

        NotekeaTheme(darkTheme = false) {
            Box(modifier = Modifier.size(width = width.dp, height = HEIGHT.dp)) {
                EditorContent(
                    state = EditorState(
                        notePath = RelativePath(value = NOTE),
                        outline = OutlineFinder().headings(text = body)
                    ),
                    buffer = TextFieldState(initialText = body),
                    platformConventions = PreviewPlatformConventions.linux,
                    onIntent = { intents += it },
                    textFocusRequester = FocusRequester(),
                    outlineTracker = EditorPaneTools().tracker,
                    outlineFocus = focus
                )
            }
        }
    }

    private fun inOutline(text: String): SemanticsMatcher = hasText(text = text) and
        hasAnyAncestor(matcher = hasContentDescription(value = OUTLINE_LIST))

    private fun ComposeUiTest.assertNone(label: String) =
        onAllNodesWithContentDescription(label = label).assertCountEquals(expectedSize = 0)

    private fun headingIntents() = intents.filter {
        it is EditorIntent.OnHeadingClick || it is EditorIntent.OnFocusRequest
    }

    @Test
    fun `a heading clicked in the margin's outline is gone to`() = runComposeUiTest {
        showNote(width = WIDE)

        onAllNodes(matcher = inOutline(text = "Steps")).onFirst().performClick()

        assertEquals(
            expected = listOf<EditorIntent>(EditorIntent.OnHeadingClick(index = 3)),
            actual = headingIntents()
        )
    }

    @Test
    fun `the outline takes the keyboard, the arrows move, Enter goes and Esc leaves`() =
        runComposeUiTest {
            showNote(width = WIDE)

            runOnIdle { focus.requester.requestFocus() }

            onNodeWithContentDescription(label = OUTLINE_LIST).performKeyInput {
                pressKey(key = Key.DirectionDown)
                pressKey(key = Key.DirectionDown)
                pressKey(key = Key.Enter)
                pressKey(key = Key.Escape)
            }

            assertEquals(
                expected = listOf<EditorIntent>(
                    EditorIntent.OnHeadingClick(index = 2),
                    EditorIntent.OnFocusRequest()
                ),
                actual = headingIntents()
            )
        }

    @Test
    fun `a narrow pane shows the outline on a button, whose list goes to a heading and closes`() =
        runComposeUiTest {
            showNote(width = NARROW)

            assertNone(label = OUTLINE_LIST)
            onNodeWithContentDescription(label = OUTLINE_BUTTON).performClick()
            onAllNodes(matcher = inOutline(text = "Cooking")).onFirst().performClick()
            assertNone(label = OUTLINE_LIST)

            assertEquals(
                expected = listOf<EditorIntent>(EditorIntent.OnHeadingClick(index = 4)),
                actual = headingIntents()
            )
        }

    @Test
    fun `the shortcut's request opens a narrow pane's outline with the keyboard in it`() =
        runComposeUiTest {
            showNote(width = NARROW)

            runOnIdle {
                scope.launch { focus.focus() }
            }

            waitForIdle()

            onAllNodes(matcher = isFocused() and hasContentDescription(value = OUTLINE_LIST))
                .assertCountEquals(expectedSize = 1)
        }

    @Test
    fun `a note without headings shows no outline, in the margin or on the toolbar`() =
        runComposeUiTest {
            showNote(width = WIDE, body = "Only a line.")
            assertNone(label = OUTLINE_LIST)
            assertNone(label = OUTLINE_BUTTON)
        }

    private companion object {
        const val BODY =
            "# Arepas\n\nA corn bread.\n\n## Ingredients\n\n- Corn flour\n\n### For the filling\n\n- Cheese\n\n" +
                "## Steps\n\nKnead the dough.\n\n### Cooking\n\nCook them.\n"
        const val HEIGHT = 600
        const val NARROW = 760
        const val NOTE = "Recipes/Arepas.md"
        const val OUTLINE_BUTTON = "Outline"
        const val OUTLINE_LIST = "Headings of this note"
        const val WIDE = 1000
    }
}
