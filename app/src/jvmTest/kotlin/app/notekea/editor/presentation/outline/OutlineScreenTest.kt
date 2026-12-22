package app.notekea.editor.presentation.outline

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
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
 * The outline at the page's right edge (design A, 2026-12-18): its dashes open the headings' card on hover, on a click
 * or on the shortcut's request; a click or Enter goes to a heading and Esc gives the keyboard back; a note without
 * headings has none.
 */
@OptIn(ExperimentalTestApi::class)
class OutlineScreenTest {
    private val intents = mutableListOf<EditorIntent>()
    private val focus = OutlineFocus()
    private lateinit var scope: CoroutineScope

    private fun ComposeUiTest.showNote(body: String = BODY) = setContent {
        scope = rememberCoroutineScope()

        NotekeaTheme(false) {
            Box(Modifier.size(WIDTH.dp, HEIGHT.dp)) {
                EditorContent(
                    EditorState(
                        RelativePath(NOTE),
                        outline = OutlineFinder().headings(body)
                    ),
                    TextFieldState(body),
                    PreviewPlatformConventions.linux,
                    { intents += it },
                    textFocusRequester = FocusRequester(),
                    outlineTracker = EditorPaneTools().tracker,
                    outlineFocus = focus
                )
            }
        }
    }

    private fun inOutline(text: String): SemanticsMatcher = hasText(text = text) and
        hasAnyAncestor(hasContentDescription(OUTLINE_LIST))

    private fun ComposeUiTest.assertNone(label: String) =
        onAllNodesWithContentDescription(label = label).assertCountEquals(0)

    private fun headingIntents() = intents.filter {
        it is EditorIntent.OnHeadingClick || it is EditorIntent.OnFocusRequest
    }

    @Test
    fun `a click on the dashes opens the headings, and one clicked is gone to`() = runComposeUiTest {
        showNote()

        assertNone(OUTLINE_LIST)
        onNodeWithContentDescription(OUTLINE).performClick()
        onAllNodes(inOutline("Steps")).onFirst().performClick()

        // The card stays while the pointer is on it, as hovering shows it.
        onRoot().performMouseInput { moveTo(Offset(10f, 10f)) }

        assertEquals(
            listOf<EditorIntent>(EditorIntent.OnHeadingClick(3)),
            headingIntents()
        )

        assertNone(OUTLINE_LIST)
    }

    @Test
    fun `the shortcut's request opens the headings with the keyboard for arrows, Enter and Esc`() = runComposeUiTest {
        showNote()

        runOnIdle {
            scope.launch { focus.focus() }
        }

        onNodeWithContentDescription(label = OUTLINE_LIST).performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionDown)
            pressKey(Key.Enter)
        }

        assertNone(OUTLINE_LIST)

        runOnIdle {
            scope.launch { focus.focus() }
        }

        onAllNodes(matcher = isFocused() and hasContentDescription(OUTLINE_LIST))
            .assertCountEquals(1)

        onNodeWithContentDescription(label = OUTLINE_LIST).performKeyInput {
            pressKey(Key.Escape)
        }

        assertEquals(
            listOf<EditorIntent>(
                EditorIntent.OnHeadingClick(2),
                EditorIntent.OnFocusRequest()
            ),
            headingIntents()
        )
    }

    @Test
    fun `hovering the dashes shows the headings, and leaving hides them`() = runComposeUiTest {
        showNote()

        onNodeWithContentDescription(label = OUTLINE).performMouseInput {
            moveTo(center)
        }

        val shown = onAllNodesWithContentDescription(OUTLINE_LIST).fetchSemanticsNodes().size

        onRoot().performMouseInput { moveTo(Offset(10f, 10f)) }
        val left = onAllNodesWithContentDescription(OUTLINE_LIST).fetchSemanticsNodes().size

        assertEquals(
            1 to 0,
            shown to left
        )
    }

    @Test
    fun `a note without headings has no outline`() = runComposeUiTest {
        showNote("Only a line.")
        assertNone(OUTLINE)
        assertNone(OUTLINE_LIST)
    }

    private companion object {
        const val BODY =
            "# Arepas\n\nA corn bread.\n\n## Ingredients\n\n- Corn flour\n\n### For the filling\n\n- Cheese\n\n" +
                "## Steps\n\nKnead the dough.\n\n### Cooking\n\nCook them.\n"
        const val HEIGHT = 600
        const val NOTE = "Recipes/Arepas.md"
        const val OUTLINE = "Outline"
        const val OUTLINE_LIST = "Headings of this note"
        const val WIDTH = 900
    }
}
