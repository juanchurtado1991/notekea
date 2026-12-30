package app.notekea.feature.graph.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.use
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.headlessScene
import app.notekea.core.ui.shortcuts.LocalShortcutDispatcher
import app.notekea.core.ui.shortcuts.ShortcutDispatcher
import app.notekea.feature.graph.presentation.model.GraphPreviewData
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class, InternalComposeUiApi::class)
class GraphContentTest {
    @Test
    fun `Mod+F finds on the graph only while its pane is the active one`() {
        assertEquals(listOf(true, false), listOf(offersFind(true), offersFind(false)))
    }

    @Test
    fun `the keyboard stays in the note's title when the note in the graph is renamed, and goes to a dot clicked`() =
        runComposeUiTest {
            var state by mutableStateOf(GraphPreviewData.state)
            val title = FocusRequester()

            setContent {
                NotekeaTheme(false) {
                    Column {
                        BasicTextField("", {}, Modifier.focusRequester(title).testTag(TITLE))
                        GraphContent(state, PreviewPlatformConventions.linux, {}, Modifier.weight(1f))
                    }
                }
            }

            runOnIdle { title.requestFocus() }
            runOnIdle { state = state.copy(selected = RelativePath("Recipes/Menu.md")) }
            waitForIdle()
            onNodeWithTag(TITLE).assertIsFocused()

            onNodeWithContentDescription("Tasks").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()
            onNodeWithTag(TITLE).assertIsNotFocused()
        }

    @Test
    fun `an empty graph with a folder hidden says how to show it, and the folder says it is off`() = runComposeUiTest {
        val state = GraphPreviewData.state.copy(
            dots = emptyList(),
            lines = emptyList(),
            excludedFolders = setOf("Guides")
        )

        setContent {
            NotekeaTheme(false) { GraphContent(state, PreviewPlatformConventions.linux, {}) }
        }

        onNodeWithText("crossed-out folder", true).assertExists()
        onNodeWithText("Guides").assertIsOff()
        onNodeWithText("Projects").assertIsOn()
    }

    private fun offersFind(isActive: Boolean): Boolean {
        val dispatcher = ShortcutDispatcher()
        val conventions = PreviewPlatformConventions.linux
        var isOffered = false

        UiThread.run {
            headlessScene(width = WIDTH, height = HEIGHT) {
                CompositionLocalProvider(LocalShortcutDispatcher provides dispatcher) {
                    NotekeaTheme(false) {
                        GraphContent(
                            GraphPreviewData.state,
                            conventions,
                            {},
                            isActive = isActive
                        )
                    }
                }
            }.use { scene ->
                scene.render(0L)

                val keyPress = KeyEvent(
                    Key.F,
                    KeyEventType.KeyDown,
                    isCtrlPressed = true
                )

                isOffered = dispatcher.dispatch(keyPress)
            }
        }

        return isOffered
    }

    private companion object {
        const val TITLE = "title"
        const val WIDTH = 800
        const val HEIGHT = 500
    }
}
