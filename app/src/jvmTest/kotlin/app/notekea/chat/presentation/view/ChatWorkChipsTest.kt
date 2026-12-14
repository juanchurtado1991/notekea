package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.context.WorkContext
import app.notekea.chat.domain.context.WorkPlace
import app.notekea.chat.presentation.model.WorkPart
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chips above the chat's question field (2026-11-13). */
@OptIn(ExperimentalTestApi::class)
class ChatWorkChipsTest {
    @Test
    fun `the place shows with its section, the selection shortened, and each x removes its part`() =
        runComposeUiTest {
            val removed = mutableListOf<WorkPart>()

            setContent {
                NotekeaTheme(darkTheme = false) {
                    ChatWorkChips(
                        working = WorkContext(
                            place = WorkPlace.NOTE,
                            name = "Recipes/Arepas",
                            section = "Ingredients",
                            selected = "Mix the water and salt, then add the flour"
                        ),
                        isPlaceShared = true,
                        isSelectedHidden = false,
                        onShare = {},
                        onRemove = { removed += it }
                    )
                }
            }

            onNodeWithText(text = "Arepas · Ingredients").assertExists()
            onNodeWithText(text = "Selected: “Mix the water and salt,…”").assertExists()

            val removes = onAllNodesWithContentDescription(label = "Don’t share with the chat")
            removes[1].performClick()
            removes[0].performClick()
            waitForIdle()

            assertEquals(
                expected = listOf(WorkPart.SELECTED, WorkPart.PLACE),
                actual = removed
            )
        }

    @Test
    fun `a place not shared shows dimmed with a plus, and a click shares it`() = runComposeUiTest {
        var shares = 0

        setContent {
            NotekeaTheme(darkTheme = false) {
                ChatWorkChips(
                    working = WorkContext(place = WorkPlace.FOLDER, name = "Journal"),
                    isPlaceShared = false,
                    isSelectedHidden = false,
                    onShare = { shares += 1 },
                    onRemove = {}
                )
            }
        }

        onNodeWithText(text = "+ Journal").performClick()
        waitForIdle()

        assertEquals(expected = 1, actual = shares)
    }
}
