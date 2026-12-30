package app.notekea.feature.chat.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.domain.finish.Remembering
import app.notekea.feature.chat.domain.turn.Chosen
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ChatAskedOptionsTest {
    private val castro = RelativePath("People/$CASTRO.md")
    private val remembering = Remembering("Laura", listOf(castro))
    private val choices = mapOf(CASTRO to Chosen(castro))

    @Test
    fun `a tick keeps one line, not one more for each click after the answer`() = runComposeUiTest {
        val remembered = mutableListOf<String>()

        setContent {
            NotekeaTheme(false) {
                ChatAskedOptions(
                    listOf(CASTRO, MENDEZ),
                    {},
                    { remembered += it },
                    choices,
                    remembering
                )
            }
        }

        onNodeWithText(REMEMBER).performClick()
        onNodeWithText(CASTRO).performClick()
        onNodeWithText(CASTRO).performClick()

        assertEquals(listOf(remembering.lineFor(castro)), remembered.toList())
    }

    @Test
    fun `the tick is still there after the list scrolled it away and back`() = runComposeUiTest {
        val remembered = mutableListOf<String>()
        lateinit var focus: FocusManager

        setContent {
            focus = LocalFocusManager.current

            NotekeaTheme(false) {
                Box(Modifier.size(PANEL_DP.dp)) {
                    LazyColumn {
                        item(ASKED) {
                            ChatAskedOptions(
                                listOf(CASTRO, MENDEZ),
                                {},
                                { remembered += it },
                                choices,
                                remembering
                            )
                        }

                        items(FILLERS, { it }) { Box(Modifier.height(PANEL_DP.dp)) }
                    }
                }
            }
        }

        onNodeWithText(REMEMBER).performClick()
        runOnIdle { focus.clearFocus() }
        onNode(matcher = hasScrollToIndexAction()).performScrollToIndex(FILLERS)
        onNodeWithText(REMEMBER).assertDoesNotExist()
        onNode(matcher = hasScrollToIndexAction()).performScrollToIndex(0)
        onNodeWithText(CASTRO).performClick()

        assertEquals(listOf(remembering.lineFor(castro)), remembered.toList())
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
