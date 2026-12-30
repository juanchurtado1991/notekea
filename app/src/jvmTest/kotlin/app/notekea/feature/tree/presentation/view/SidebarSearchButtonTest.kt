package app.notekea.feature.tree.presentation.view

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.ui.UiThread
import app.notekea.feature.tree.presentation.filepreview.PreviewNoteContent
import app.notekea.feature.tree.presentation.model.TreePreviewData
import kotlin.test.Test
import kotlin.test.assertEquals

class SidebarSearchButtonTest {
    @Test
    fun `clicking search notes in the sidebar opens the search`() {
        var searches = 0

        UiThread.run {
            ImageComposeScene(
                width = WINDOW_WIDTH,
                height = WINDOW_HEIGHT,
                density = Density(DENSITY)
            ) {
                NotekeaTheme(false) {
                    VaultTreeContent(
                        TreePreviewData.state(),
                        TreePreviewData.VAULT_NAME,
                        {},
                        SidebarRailActions({
                            searches++
                        })
                    ) { PreviewNoteContent(TreePreviewData.state().selectedPath) }
                }
            }.use { scene ->
                scene.render(0L)

                listOf(SEARCH_BUTTON, TREE_ROW).forEach { position ->
                    scene.sendPointerEvent(PointerEventType.Press, position)

                    scene.sendPointerEvent(PointerEventType.Release, position)

                    scene.render(FRAME_NANOS)
                }
            }
        }

        assertEquals(1, searches)
    }

    companion object {
        private const val DENSITY = 1.5f
        private const val FRAME_NANOS = 16_000_000L
        private const val WINDOW_HEIGHT = 560
        private const val WINDOW_WIDTH = 1_100
        private val SEARCH_BUTTON = Offset(30f, 86f)
        private val TREE_ROW = Offset(190f, 295f)
    }
}
