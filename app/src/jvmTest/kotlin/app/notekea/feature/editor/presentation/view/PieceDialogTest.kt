package app.notekea.feature.editor.presentation.view

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.TestTags
import app.notekea.core.designsystem.platform.LocalPlatformConventions
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.platform.domain.DialogButtonOrder
import app.notekea.feature.editor.domain.blocks.PieceContent
import app.notekea.feature.editor.presentation.model.PieceDraft
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PieceDialogTest {
    private val saved = mutableListOf<PieceContent>()
    private val picked = mutableListOf<PieceContent.Link>()
    private var removed = 0

    @Test
    fun `code is saved with the language of the menu and the lines written in it`() = runComposeUiTest {
        show(PieceContent.Code("kotlin", "val a = 1"))
        onNodeWithText("Kotlin").performClick()
        onNodeWithText("Python").performClick()
        onNodeWithTag(testTag = TestTags.PIECE_TEXT).performTextReplacement("a = 1\nb = 2")
        onNodeWithText(SAVE).performClick()

        assertEquals(listOf<PieceContent>(PieceContent.Code("python", "a = 1\nb = 2")), saved)
    }

    @Test
    fun `a language the menu does not offer is kept while another is not chosen`() = runComposeUiTest {
        show(PieceContent.Code("mermaid", "graph TD"))
        onNodeWithText("mermaid").assertExists()
        onNodeWithText(SAVE).performClick()

        assertEquals(listOf<PieceContent>(PieceContent.Code("mermaid", "graph TD")), saved)
    }

    @Test
    fun `a link with no address is not saved and says why, and it can be removed`() = runComposeUiTest {
        val site = "https://example.com"

        show(PieceContent.Link("a", site, false), 0..1)

        onNodeWithTag(TestTags.PIECE_DETAIL).performTextClearance()
        onNodeWithText(SAVE).performClick()
        onNodeWithText(MISSING).assertExists()
        onNodeWithText(REMOVE).performClick()

        assertEquals(emptyList<PieceContent>() to 1, saved.toList() to removed)
    }

    @Test
    fun `the note of a link is looked for, never typed`() = runComposeUiTest {
        show(PieceContent.Link("a", "Arepas", true))
        onNodeWithTag(testTag = TestTags.PIECE_TEXT).performTextReplacement("the dish")

        onNodeWithTag(testTag = TestTags.PIECE_DETAIL)
            .assert(hasSetTextAction().not())
            .performClick()

        assertEquals(listOf(PieceContent.Link("the dish", "Arepas", true)), picked)
    }

    @Test
    fun `a video's address is edited with its title, and is one of YouTube's`() = runComposeUiTest {
        val video = PieceContent.Title("A video", "https://youtu.be/abcdefghijk")

        show(video, 0..1)

        val address = onNodeWithTag(TestTags.PIECE_DETAIL)
        address.performTextReplacement("https://example.com")
        onNodeWithText(SAVE).performClick()
        onNodeWithText("Write a YouTube", true).assertExists()
        address.performTextReplacement("youtu.be/lmnopqrstuv")
        onNodeWithText(SAVE).performClick()

        assertEquals(listOf<PieceContent>(video.copy(address = "https://youtu.be/lmnopqrstuv")), saved)
    }

    @Test
    fun `a new link's address is asked for, checked and made whole`() = runComposeUiTest {
        show(PieceContent.Link("a site", "", false))
        val address = onNodeWithTag(TestTags.PIECE_DETAIL)
        address.assertIsFocused()
        onNodeWithText(REMOVE).assertDoesNotExist()
        address.performTextReplacement("two words")
        onNodeWithText(SAVE).performClick()
        onNodeWithText(MISSING).assertExists()
        address.performTextReplacement("example.com")
        onNodeWithText(SAVE).performClick()

        assertEquals(listOf<PieceContent>(PieceContent.Link("a site", "https://example.com", false)), saved)
    }

    @Test
    fun `what was typed stays when the piece is found gone`() = runComposeUiTest {
        val opened = PieceDraft(PieceContent.Link("a", "https://example.com", false), 0..1)
        var draft by mutableStateOf(opened)

        setContent {
            NotekeaTheme(false) {
                PieceDialog(draft, {}, {}, { draft = opened.copy(isGone = true) }, {})
            }
        }

        onNodeWithTag(TestTags.PIECE_TEXT).performTextReplacement("typed")
        onNodeWithText(REMOVE).performClick()
        waitForIdle()
        onNodeWithTag(TestTags.PIECE_TEXT).assertTextContains("typed")
    }

    @Test
    fun `Windows shows Save before Cancel`() = runComposeUiTest {
        show(PieceContent.Code("kotlin", "val a = 1"), buttonOrder = DialogButtonOrder.PRIMARY_THEN_CANCEL)
        val save = onNodeWithText(SAVE).getUnclippedBoundsInRoot()
        val cancel = onNodeWithText(CANCEL).getUnclippedBoundsInRoot()
        assertTrue(save.left < cancel.left)
    }

    private fun ComposeUiTest.show(
        content: PieceContent,
        range: IntRange? = null,
        buttonOrder: DialogButtonOrder = DialogButtonOrder.CANCEL_THEN_PRIMARY
    ) = setContent {
        val conventions = PreviewPlatformConventions.linux.copy(dialogButtonOrder = buttonOrder)

        CompositionLocalProvider(LocalPlatformConventions provides conventions) {
            NotekeaTheme(false) {
                PieceDialog(
                    PieceDraft(content, range),
                    { saved += it },
                    { picked += it },
                    {
                        removed++
                    },
                    {}
                )
            }
        }
    }

    private companion object {
        const val CANCEL = "Cancel"
        const val MISSING = "Write a web address, such as https://example.com."
        const val REMOVE = "Remove link"
        const val SAVE = "Save"
    }
}
