package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.center
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** A link shows a button to edit it under the pointer, in the cursor's block and in the drawn ones. */
@OptIn(ExperimentalTestApi::class)
class EditorLinkEditTest {
    private val sent = mutableListOf<EditorIntent>()

    @Test
    fun `the pointer over a link of the cursor's block shows its button, which edits that link`() =
        runComposeUiTest {
            show(cursor = 0)

            edit(
                text = onAllNodes(matcher = hasSetTextAction())[1],
                link = SITE
            )

            assertEquals(expected = listOf(rangeOf(link = FIRST)), actual = edited())
        }

    @Test
    fun `and over a link of a drawn block, past a tag and a bare address, edits that one`() =
        runComposeUiTest {
            show(cursor = 0)
            val isDrawn = hasText(text = DOUGH, substring = true) and !hasSetTextAction()
            edit(text = onNode(matcher = isDrawn), link = DOUGH)
            assertEquals(expected = listOf(rangeOf(link = SECOND)), actual = edited())
        }

    @Test
    fun `an address alone has its button too, in a drawn block`() = runComposeUiTest {
        show(cursor = 0)
        val isDrawn = hasText(text = DOUGH, substring = true) and !hasSetTextAction()
        edit(text = onNode(matcher = isDrawn), link = ALONE)
        assertEquals(expected = listOf(rangeOf(link = ALONE)), actual = edited())
    }

    // It was drawn on the end of a link with nothing after it, and took the link's clicks.
    @Test
    fun `the button is never over its link, at the end of a short line or of a full one`() =
        listOf("Go to $SECOND", "word ".repeat(n = WORDS) + SECOND).forEach { line ->
            runComposeUiTest {
                show(cursor = 0, note = "First\n\n$line")
                val isDrawn = hasText(text = DOUGH, substring = true) and !hasSetTextAction()
                val text = onNode(matcher = isDrawn)
                val layout = layoutOf(text = text)
                val last = layout.layoutInput.text.lastIndex
                val link = layout.getBoundingBox(offset = last)
                text.performMouseInput { moveTo(position = link.center) }
                waitForIdle()
                val button = onNode(matcher = hasContentDescription(value = BUTTON))
                val place = button.fetchSemanticsNode().boundsInRoot
                val shown = link.translate(offset = text.fetchSemanticsNode().boundsInRoot.topLeft)

                assertFalse(
                    actual = place.deflate(delta = 1f).overlaps(other = shown),
                    message = "$place over $shown"
                )
            }
        }

    @Test
    fun `no button is shown away from a link`() = runComposeUiTest {
        show(cursor = 0)
        assertEquals(expected = 0, actual = buttons())
    }

    private fun ComposeUiTest.buttons(): Int =
        onAllNodes(matcher = hasContentDescription(value = BUTTON)).fetchSemanticsNodes().size

    private fun edited(): List<IntRange> =
        sent.filterIsInstance<EditorIntent.OnPieceEdit>().map { it.range }

    private fun rangeOf(link: String): IntRange {
        val start = BODY.indexOf(string = link)
        return start until start + link.length
    }

    /** Moves the pointer over [link] of the [text] shown and clicks the button that comes. */
    private fun ComposeUiTest.edit(text: SemanticsNodeInteraction, link: String) {
        val layout = layoutOf(text = text)
        val place = layout.layoutInput.text.text.indexOf(string = link) + 2
        val at: Offset = layout.getBoundingBox(offset = place).center

        text.performMouseInput {
            moveTo(position = at)
            moveBy(delta = Offset(x = 1f, y = 0f))
        }

        waitForIdle()
        val button = onNode(matcher = hasContentDescription(value = BUTTON))
        button.performMouseInput { moveTo(position = center) }
        waitForIdle()
        button.performMouseInput { click() }
    }

    private fun layoutOf(text: SemanticsNodeInteraction): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()

        text
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)

        return layouts.single()
    }

    private fun ComposeUiTest.show(cursor: Int, note: String = BODY) {
        setContent {
            NotekeaTheme(darkTheme = false) {
                EditorContent(
                    state = EditorState(notePath = RelativePath(value = "Note.md")),
                    buffer = TextFieldState(
                        initialText = note,
                        initialSelection = TextRange(index = cursor)
                    ),
                    platformConventions = PreviewPlatformConventions.linux,
                    onIntent = { sent += it }
                )
            }
        }

        waitForIdle()
    }

    private companion object {
        const val ALONE = "https://example.org"
        const val BUTTON = "Edit link"
        const val DOUGH = "the dough"
        const val SITE = "a site"
        const val FIRST = "[$SITE](https://example.com)"
        const val SECOND = "[[Dough|$DOUGH]]"
        const val WORDS = 17
        const val BODY = "See $FIRST here\n\nA #tag, $ALONE and $SECOND too"
    }
}
