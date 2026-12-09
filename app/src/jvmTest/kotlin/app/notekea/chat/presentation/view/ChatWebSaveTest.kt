package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.plan.ReadPage
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The web's findings offered to keep: a new note asked with the pages read, and No hides the offer. */
@OptIn(ExperimentalTestApi::class)
class ChatWebSaveTest {
    @Test
    fun `a new note is asked with the pages read, and No hides the offer`() {
        val asked = mutableListOf<String>()

        runComposeUiTest {
            setContent {
                NotekeaTheme(darkTheme = false) {
                    ChatWebSave(
                        question = "tomatoes in pots",
                        pages = listOf(
                            ReadPage(address = "https://example.org/tomatoes", text = "Tomatoes")
                        ),
                        onSave = { asked += it }
                    )
                }
            }

            onNodeWithText(text = "New note").performClick()
            onNodeWithText(text = "No").performClick()
            onAllNodesWithText(text = "Keep what I found?").assertCountEquals(expectedSize = 0)
        }

        assertEquals(
            expected = listOf(
                "Write a new note with what these pages say about tomatoes in pots, citing each: " +
                    "https://example.org/tomatoes"
            ),
            actual = asked
        )
    }
}
