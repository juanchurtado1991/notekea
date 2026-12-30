package app.notekea.feature.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.domain.writing.ReadPage
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ChatWebSaveTest {
    @Test
    fun `a new note is asked with the pages read, and No closes the offer`() {
        val asked = mutableListOf<String>()
        var closed = 0

        runComposeUiTest {
            setContent {
                NotekeaTheme(false) {
                    ChatWebSave(
                        "tomatoes in pots",
                        listOf(ReadPage("https://example.org/tomatoes", "Tomatoes")),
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
                1
            ),
            asked + closed
        )
    }
}
