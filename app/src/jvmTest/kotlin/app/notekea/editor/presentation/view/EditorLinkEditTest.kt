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
    fun `the pointer over a link of the cursor's block shows its button, which edits that link`() = runComposeUiTest {
        show(0)

        edit(
            onAllNodes(matcher = hasSetTextAction())[1],
            SITE
        )

        assertEquals(listOf(rangeOf(FIRST)), edited())
    }

    @Test
    fun `and over a link of a drawn block, past a tag and a bare address, edits that one`() = runComposeUiTest {
        show(0)
        val isDrawn = hasText(text = DOUGH, substring = true) and !hasSetTextAction()
        edit(onNode(isDrawn), DOUGH)
        assertEquals(listOf(rangeOf(SECOND)), edited())
    }

    @Test
    fun `an address alone has its button too, in a drawn block`() = runComposeUiTest {
        show(0)
        val isDrawn = hasText(text = DOUGH, substring = true) and !hasSetTextAction()
        edit(onNode(isDrawn), ALONE)
        assertEquals(listOf(rangeOf(ALONE)), edited())
    }

    // It was drawn on the end of a link with nothing after it, and took the link's clicks.
    @Test
    fun `the button is never over its link, at the end of a short line or of a full one`() =
        listOf("Go to $SECOND", "word ".repeat(n = WORDS) + SECOND).forEach { line ->
            runComposeUiTest {
                show(0, "First\n\n$line")
                val isDrawn = hasText(text = DOUGH, substring = true) and !hasSetTextAction()
                val text = onNode(isDrawn)
                val layout = layoutOf(text)
                val last = layout.layoutInput.text.lastIndex
                val link = layout.getBoundingBox(last)
                text.performMouseInput { moveTo(link.center) }
                waitForIdle()
                val button = onNode(hasContentDescription(BUTTON))
                val place = button.fetchSemanticsNode().boundsInRoot
                val shown = link.translate(text.fetchSemanticsNode().boundsInRoot.topLeft)

                assertFalse(
                    place.deflate(delta = 1f).overlaps(shown),
                    "$place over $shown"
                )
            }
        }

    @Test
    fun `no button is shown away from a link`() = runComposeUiTest {
        show(0)
        assertEquals(0, buttons())
    }

    private fun ComposeUiTest.buttons(): Int = onAllNodes(hasContentDescription(BUTTON)).fetchSemanticsNodes().size

    private fun edited(): List<IntRange> = sent.filterIsInstance<EditorIntent.OnPieceEdit>().map { it.range }

    private fun rangeOf(link: String): IntRange {
        val start = BODY.indexOf(link)
        return start until start + link.length
    }

    /** Moves the pointer over [link] of the [text] shown and clicks the button that comes. */
    private fun ComposeUiTest.edit(text: SemanticsNodeInteraction, link: String) {
        val layout = layoutOf(text)
        val place = layout.layoutInput.text.text
            .indexOf(string = link) + 2
        val at: Offset = layout.getBoundingBox(place).center

        text.performMouseInput {
            moveTo(at)
            moveBy(Offset(1f, 0f))
        }

        waitForIdle()
        val button = onNode(hasContentDescription(BUTTON))
        button.performMouseInput { moveTo(center) }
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
            NotekeaTheme(false) {
                EditorContent(
                    EditorState(RelativePath("Note.md")),
                    TextFieldState(
                        note,
                        TextRange(cursor)
                    ),
                    PreviewPlatformConventions.linux,
                    { sent += it }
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
