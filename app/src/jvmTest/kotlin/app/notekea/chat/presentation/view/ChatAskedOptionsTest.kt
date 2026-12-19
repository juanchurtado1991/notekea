package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.chat.domain.finish.Remembering
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The "remember this" tick under the answers to a question back: one line kept per tick, wherever the list scrolls. */
@OptIn(ExperimentalTestApi::class)
class ChatAskedOptionsTest {
    private val remembering = Remembering(
        said = "Laura",
        notes = listOf(RelativePath(value = "People/$CASTRO.md"))
    )

    @Test
    fun `a tick keeps one line, not one more for each click after the answer`() = runComposeUiTest {
        val remembered = mutableListOf<String>()

        setContent {
            NotekeaTheme(darkTheme = false) {
                ChatAskedOptions(
                    options = listOf(CASTRO, MENDEZ),
                    onChoose = {},
                    onRemember = { remembered += it },
                    remembering = remembering
                )
            }
        }

        onNodeWithContentDescription(label = REMEMBER).performClick()
        onNodeWithText(text = CASTRO).performClick()
        onNodeWithText(text = CASTRO).performClick()

        assertEquals(
            expected = listOfNotNull(remembering.lineFor(option = CASTRO)),
            actual = remembered.toList()
        )
    }

    @Test
    fun `the tick is still there after the list scrolled it away and back`() = runComposeUiTest {
        val remembered = mutableListOf<String>()
        lateinit var focus: FocusManager

        setContent {
            focus = LocalFocusManager.current

            NotekeaTheme(darkTheme = false) {
                Box(modifier = Modifier.size(size = PANEL_DP.dp)) {
                    LazyColumn {
                        item(key = ASKED) {
                            ChatAskedOptions(
                                options = listOf(CASTRO, MENDEZ),
                                onChoose = {},
                                onRemember = { remembered += it },
                                remembering = remembering
                            )
                        }

                        items(
                            count = FILLERS,
                            key = { it }
                        ) { Box(modifier = Modifier.height(height = PANEL_DP.dp)) }
                    }
                }
            }
        }

        onNodeWithContentDescription(label = REMEMBER).performClick()
        // The person goes on elsewhere, as to the question field: the focus no longer holds the item in the list.
        runOnIdle { focus.clearFocus() }
        onNode(matcher = hasScrollToIndexAction()).performScrollToIndex(index = FILLERS)
        onNodeWithContentDescription(label = REMEMBER).assertDoesNotExist()
        onNode(matcher = hasScrollToIndexAction()).performScrollToIndex(index = 0)
        onNodeWithText(text = CASTRO).performClick()

        assertEquals(
            expected = listOfNotNull(remembering.lineFor(option = CASTRO)),
            actual = remembered.toList()
        )
    }

    private companion object {
        const val CASTRO = "Laura Castro"
        const val MENDEZ = "Laura Méndez"
        const val REMEMBER = "Remember for next time"
        const val ASKED = "asked"
        const val PANEL_DP = 320
        const val FILLERS = 6
    }
}
