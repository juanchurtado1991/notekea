package app.notekea.shell.presentation.workspace.sidepanel

import androidx.compose.material3.Text
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickDescription
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.texts
import kotlin.test.Test
import kotlin.test.assertEquals

/** The side panel, the chat's since 2026-12-18, rendered headless: it holds the chat, and its button minimizes it. */
class SidePanelScreenTest {
    private val clock = SceneClock()

    @Test
    fun `the panel holds the chat, and its minimize button hides it`() {
        var hidden = 0
        var texts = emptyList<String>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(density = 1f)) {
                NotekeaTheme(darkTheme = false) {
                    SidePanel(
                        platformConventions = PreviewPlatformConventions.linux,
                        onHide = {
                            hidden++
                        },
                        chat = { Text(text = CHAT_TEXT) }
                    )
                }
            }.use { scene ->
                clock.settle(scene = scene)
                texts = scene.texts()

                scene.clickDescription(description = "Minimize side panel") {
                    clock.settle(scene = scene)
                }
            }
        }

        assertEquals(
            expected = listOf(true, false, true),
            actual = listOf(CHAT_TEXT in texts, "Note info" in texts, hidden == 1)
        )
    }

    companion object {
        private const val CHAT_TEXT = "The chat"
        private const val HEIGHT = 560
        private const val WIDTH = 340
    }
}
