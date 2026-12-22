package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.nodes
import app.notekea.core.presentation.texts
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A section header rendered headless and hovered: only a header with a shortcut has a tooltip,
 * since one repeating the title would cover the section's first row.
 */
class NotekeaSectionHeaderTest {
    @Test
    fun `only a header with a shortcut shows a tooltip on hover`() {
        val hovered = listOf(BOOKMARKS, OUTLINE).map { title -> tooltipShown(title) }

        assertEquals(
            listOf(false, true),
            hovered
        )
    }

    private fun tooltipShown(title: String): Boolean {
        var isShown = false

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    Column {
                        NotekeaSectionHeader(BOOKMARKS, onToggle = {})

                        NotekeaSectionHeader(
                            OUTLINE,
                            onToggle = {},
                            shortcutHint = SHORTCUT
                        )
                    }
                }
            }.use { scene ->
                scene.render(0L)

                val header = scene.nodes().first { node ->
                    node
                        .config
                        .getOrNull(SemanticsProperties.Text)
                        ?.any { it.text == title } == true
                }

                scene.sendPointerEvent(
                    PointerEventType.Move,
                    Offset(1f, 1f)
                )

                scene.sendPointerEvent(
                    PointerEventType.Move,
                    header.boundsInRoot.center
                )

                repeat(HOVER_FRAMES) { scene.render((it + 1) * FRAME_NANOS) }

                // The header writes its title as it is, so a tooltip is a second text that starts with it.
                isShown = scene.texts().count { it.startsWith(title) } > 1
            }
        }

        return isShown
    }

    companion object {
        private const val BOOKMARKS = "Bookmarks"
        private const val FRAME_NANOS = 250_000_000L
        private const val HEIGHT = 300
        private const val HOVER_FRAMES = 8
        private const val OUTLINE = "Outline"
        private const val SHORTCUT = "Ctrl+Shift+O"
        private const val WIDTH = 400
    }
}
