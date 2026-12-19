package app.notekea.editor.presentation.view

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.presentation.TestTags
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.presentation.model.PieceDraft
import kotlin.test.Test
import kotlin.test.assertEquals

/** The dialog of a code block, a query, a link or a video's title. */
@OptIn(ExperimentalTestApi::class)
class PieceDialogTest {
    private val saved = mutableListOf<PieceContent>()
    private val picked = mutableListOf<PieceContent.Link>()
    private var removed = 0

    @Test
    fun `code is saved with the language of the menu and the lines written in it`() =
        runComposeUiTest {
            show(content = PieceContent.Code(language = "kotlin", text = "val a = 1"))
            onNodeWithText(text = "Kotlin").performClick()
            onNodeWithText(text = "Python").performClick()
            onNodeWithTag(testTag = TestTags.PIECE_TEXT).performTextReplacement(text = "a = 1\nb = 2")
            onNodeWithText(text = SAVE).performClick()

            assertEquals(
                expected = listOf<PieceContent>(
                    PieceContent.Code(language = "python", text = "a = 1\nb = 2")
                ),
                actual = saved
            )
        }

    @Test
    fun `a language the menu does not offer is kept while another is not chosen`() =
        runComposeUiTest {
            show(content = PieceContent.Code(language = "mermaid", text = "graph TD"))
            onNodeWithText(text = "mermaid").assertExists()
            onNodeWithText(text = SAVE).performClick()

            assertEquals(
                expected = listOf<PieceContent>(
                    PieceContent.Code(language = "mermaid", text = "graph TD")
                ),
                actual = saved
            )
        }

    @Test
    fun `a link with no address is not saved and says why, and it can be removed`() =
        runComposeUiTest {
            val site = "https://example.com"

            show(
                content = PieceContent.Link(text = "a", address = site, isNote = false),
                range = 0..1
            )

            onNodeWithTag(testTag = TestTags.PIECE_DETAIL).performTextClearance()
            onNodeWithText(text = SAVE).performClick()
            onNodeWithText(text = MISSING).assertExists()
            onNodeWithText(text = REMOVE).performClick()

            assertEquals(
                expected = emptyList<PieceContent>() to 1,
                actual = saved.toList() to removed
            )
        }

    @Test
    fun `the note of a link is looked for, never typed`() = runComposeUiTest {
        show(content = PieceContent.Link(text = "a", address = "Arepas", isNote = true))
        onNodeWithTag(testTag = TestTags.PIECE_TEXT).performTextReplacement(text = "the dish")

        onNodeWithTag(testTag = TestTags.PIECE_DETAIL)
            .assert(matcher = hasSetTextAction().not())
            .performClick()

        assertEquals(
            expected = listOf(PieceContent.Link("the dish", address = "Arepas", isNote = true)),
            actual = picked
        )
    }

    @Test
    fun `a video's address is edited with its title, and is one of YouTube's`() = runComposeUiTest {
        val video = PieceContent.Title(title = "A video", address = "https://youtu.be/abcdefghijk")

        show(
            content = video,
            range = 0..1
        )

        val address = onNodeWithTag(testTag = TestTags.PIECE_DETAIL)
        address.performTextReplacement(text = "https://example.com")
        onNodeWithText(text = SAVE).performClick()
        onNodeWithText(text = "Write a YouTube", substring = true).assertExists()
        address.performTextReplacement(text = "youtu.be/lmnopqrstuv")
        onNodeWithText(text = SAVE).performClick()

        assertEquals(
            expected = listOf<PieceContent>(video.copy(address = "https://youtu.be/lmnopqrstuv")),
            actual = saved
        )
    }

    @Test
    fun `a new link's address is asked for, checked and made whole`() = runComposeUiTest {
        show(content = PieceContent.Link(text = "a site", address = "", isNote = false))
        val address = onNodeWithTag(testTag = TestTags.PIECE_DETAIL)
        address.assertIsFocused()
        onNodeWithText(text = REMOVE).assertDoesNotExist()
        address.performTextReplacement(text = "two words")
        onNodeWithText(text = SAVE).performClick()
        onNodeWithText(text = MISSING).assertExists()
        address.performTextReplacement(text = "example.com")
        onNodeWithText(text = SAVE).performClick()

        assertEquals(
            expected = listOf<PieceContent>(
                PieceContent.Link("a site", address = "https://example.com", isNote = false)
            ),
            actual = saved
        )
    }

    private fun ComposeUiTest.show(content: PieceContent, range: IntRange? = null) = setContent {
        NotekeaTheme(darkTheme = false) {
            PieceDialog(
                draft = PieceDraft(content = content, range = range),
                onSave = { saved += it },
                onNotePick = { picked += it },
                onRemoveLink = {
                    removed++
                },
                onClose = {}
            )
        }
    }

    private companion object {
        const val MISSING = "Write a web address, such as https://example.com."
        const val REMOVE = "Remove link"
        const val SAVE = "Save"
    }
}
