package app.notekea.tree.presentation.view

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlin.test.Test
import kotlin.test.assertEquals

/** A row's menu in the tree offers "New note from template", between New note and New folder. */
class TreeTemplateMenuTest {
    @Test
    fun `new note from template in a row's menu asks for a template`() {
        val intents = mutableListOf<VaultTreeIntent>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    VaultTreeContent(
                        TreePreviewData.state(),
                        TreePreviewData.VAULT_NAME,
                        { intents += it },
                        SidebarRailActions()
                    ) {}
                }
            }.use { scene ->
                var frame = 0L

                val settle = {
                    repeat(SETTLE_FRAMES) {
                        scene.render((frame++) * FRAME_NANOS)
                    }
                }

                settle()

                scene.sendPointerEvent(PointerEventType.Move, ROW)

                settle()

                click(
                    scene,
                    ROW,
                    PointerButton.Secondary,
                    settle
                )

                scene.sendPointerEvent(PointerEventType.Move, MENU_ITEM)

                click(
                    scene,
                    MENU_ITEM,
                    PointerButton.Primary,
                    settle
                )
            }
        }

        assertEquals(
            listOf<VaultTreeIntent>(VaultTreeIntent.OnNewNoteFromTemplateClick),
            intents.filterIsInstance<VaultTreeIntent.OnNewNoteFromTemplateClick>()
        )
    }

    /** Presses and releases [button] at [position], letting the menu open or close between the two. */
    private fun click(
        scene: ImageComposeScene,
        position: Offset,
        button: PointerButton,
        settle: () -> Unit
    ) {
        listOf(PointerEventType.Press, PointerEventType.Release).forEach { type ->
            val isPressed = type == PointerEventType.Press

            scene.sendPointerEvent(
                type,
                position,
                buttons = PointerButtons(
                    isPressed && button == PointerButton.Primary,
                    isPressed && button == PointerButton.Secondary
                ),
                button = button
            )

            settle()
        }
    }

    companion object {
        private const val FRAME_NANOS = 16_000_000L
        private const val HEIGHT = 420
        private const val SETTLE_FRAMES = 10
        private const val WIDTH = 1000
        private val MENU_ITEM = Offset(260f, 121f)
        private val ROW = Offset(150f, 75f)
    }
}
