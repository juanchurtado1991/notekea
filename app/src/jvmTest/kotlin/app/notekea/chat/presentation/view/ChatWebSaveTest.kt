package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The web's findings offered to keep: a new note asked with the pages read, and No hides the offer. */
@OptIn(ExperimentalTestApi::class)
class ChatWebSaveTest {
    @Test
    fun `a new note is asked with the pages read, and New note and No both close the offer`() {
        val asked = mutableListOf<String>()
        var closed = 0

        runComposeUiTest {
            setContent {
                NotekeaTheme(false) {
                    ChatWebSave(
                        "tomatoes in pots",
                        listOf(
                            ReadPage("https://example.org/tomatoes", "Tomatoes")
                        ),
                        { asked += it },
                        { closed += 1 }
                    )
                }
            }

            onNodeWithText("New note").performClick()
            onNodeWithText("No").performClick()
        }

        assertEquals(
            listOf<Any>(
                "Write a new note with what these pages say about tomatoes in pots, citing each: " +
                    "https://example.org/tomatoes",
                2
            ),
            asked + closed
        )
    }
}
