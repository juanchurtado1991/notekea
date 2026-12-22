package app.notekea.graph.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.use
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LocalShortcutDispatcher
import app.notekea.core.presentation.platform.ShortcutDispatcher
import app.notekea.graph.presentation.model.GraphPreviewData
import kotlin.test.Test
import kotlin.test.assertEquals

/** The graph tab beside an editor. */
@OptIn(InternalComposeUiApi::class)
class GraphContentTest {
    // Review: in a split, the graph took Mod+F from the note the keyboard was in.
    @Test
    fun `Mod+F finds on the graph only while its pane is the active one`() {
        assertEquals(
            listOf(true, false),
            listOf(offersFind(true), offersFind(false))
        )
    }

    private fun offersFind(isActive: Boolean): Boolean {
        val dispatcher = ShortcutDispatcher()
        val conventions = PreviewPlatformConventions.linux
        var isOffered = false

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT) {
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
        const val WIDTH = 800
        const val HEIGHT = 500
    }
}
