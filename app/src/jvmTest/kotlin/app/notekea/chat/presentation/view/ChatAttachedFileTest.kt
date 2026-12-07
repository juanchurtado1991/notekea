package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.context.AttachedFile
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.presentation.model.AttachProblem
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The file dropped on the chat: its name and size, what to make of it, and why a file was not taken. */
@OptIn(ExperimentalTestApi::class)
class ChatAttachedFileTest {
    @Test
    fun `the card shows the file and asks what its button says`() = runComposeUiTest {
        val done = mutableListOf<String>()

        setContent {
            NotekeaTheme(darkTheme = false) {
                ChatAttachedFile(
                    isReading = false,
                    attached = FILE,
                    problem = null,
                    onRemove = { done.add(REMOVED) },
                    onAsk = { done.add(it) }
                )
            }
        }

        onNodeWithText(text = "Clase.pdf").assertExists()
        onNodeWithText(text = "PDF · 1200 words").assertExists()
        onNodeWithText(text = "Notes by topic").performClick()
        onNodeWithText(text = "Study cards").performClick()
        onNodeWithContentDescription(label = "Remove the file").performClick()
        val expected = listOf(TOPICS, CARDS, REMOVED)
        assertEquals(expected = expected, actual = done)
    }

    // The developer's use of 2026-12-07: in a chat in Spanish, the card's button asked in English, and the chat
    // answered in English. Its request is in the chat's language.
    @Test
    fun `the card asks in the chat's language`() = runComposeUiTest {
        val done = mutableListOf<String>()

        setContent {
            NotekeaTheme(darkTheme = false) {
                ChatAttachedFile(
                    isReading = false,
                    attached = FILE,
                    problem = null,
                    onRemove = {},
                    onAsk = { done.add(it) },
                    language = ReplyLanguage.SPANISH
                )
            }
        }

        onNodeWithText(text = "Study cards").performClick()

        val expected = listOf("Crea una nota del archivo adjunto, con sus tarjetas de estudio")
        assertEquals(expected = expected, actual = done)
    }

    @Test
    fun `a file not taken says why`() = runComposeUiTest {
        setContent {
            NotekeaTheme(darkTheme = false) {
                ChatAttachedFile(
                    isReading = false,
                    attached = null,
                    problem = AttachProblem.UNSUPPORTED,
                    onRemove = {},
                    onAsk = {}
                )
            }
        }

        onNodeWithText(text = UNSUPPORTED).assertExists()
    }

    private companion object {
        val FILE = AttachedFile(name = "Clase.pdf", text = "", words = 1_200, isCut = false)

        const val TOPICS = "Create notes by topic from the attached file"
        const val CARDS = "Create a note from the attached file, with its study cards"
        const val REMOVED = "removed"

        const val UNSUPPORTED =
            "Notekea reads documents (PDF, Word, Excel, PowerPoint, OpenDocument, EPUB, HTML), notes " +
                "and text files; not this one."
    }
}
