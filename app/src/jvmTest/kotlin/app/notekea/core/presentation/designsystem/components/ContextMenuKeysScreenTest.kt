package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuState
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTabStrip
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTabStripItem
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.keyDown
import app.notekea.core.presentation.keyUp
import app.notekea.core.presentation.nodes
import app.notekea.core.presentation.texts
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A menu works from the keyboard: Shift+F10 and the Menu key open it on what has the keyboard, a tab or a row among
 * them; Right goes into a submenu, its rows take Enter, and Left comes back.
 */
class ContextMenuKeysScreenTest {
    private val clock = SceneClock(6)

    @Test
    fun `the Menu key and Shift+F10 open the menu of what has the keyboard`() {
        val shown = listOf(
            keyDown(Key.Menu),
            keyDown(Key.F10, true)
        ).map { key ->
            var isShown = false

            UiThread.run {
                menuScene().use { scene ->
                    clock.settle(scene)
                    scene.sendKeyEvent(keyDown(Key.Tab))
                    clock.settle(scene)
                    scene.sendKeyEvent(key)
                    clock.settle(scene)
                    isShown = PARENT in scene.texts()
                }
            }

            isShown
        }

        assertEquals(
            listOf(true, true),
            shown
        )
    }

    @Test
    fun `the Menu key opens the selected tab's menu, which takes the keyboard`() {
        var isShown = false
        var chosen = 0

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    NotekeaTabStrip(
                        listOf(
                            NotekeaTabStripItem(TAB, TAB)
                        ),
                        0,
                        true,
                        CHILD,
                        {},
                        {},
                        { _, _ -> },
                        { _, _ -> },
                        menuOf = {
                            listOf(
                                listOf(
                                    NotekeaMenuItem(
                                        PARENT,
                                        {
                                            chosen++
                                        }
                                    )
                                )
                            )
                        }
                    )
                }
            }.use { scene ->
                clock.settle(scene)
                scene.sendKeyEvent(keyDown(Key.Tab))
                clock.settle(scene)
                scene.sendKeyEvent(keyDown(Key.Menu))
                clock.settle(scene)
                isShown = PARENT in scene.texts()
                press(scene, Key.DirectionDown)
                press(scene, Key.Enter)
            }
        }

        assertEquals(
            true to 1,
            isShown to chosen
        )
    }

    @Test
    fun `Right goes into a submenu, Left comes back, and Enter chooses in it`() {
        var chosen = 0
        var inside = false
        var afterLeft = true

        UiThread.run {
            menuScene(
                isOpen = true,
                onChild = {
                    chosen++
                }
            ).use { scene ->
                clock.settle(scene)
                press(scene, Key.DirectionDown)
                press(scene, Key.DirectionRight)
                inside = CHILD in scene.texts()
                press(scene, Key.DirectionLeft)
                afterLeft = CHILD in scene.texts()
                press(scene, Key.DirectionRight)
                press(scene, Key.Enter)
            }
        }

        assertEquals(
            Triple(true, false, 1),
            Triple(inside, afterLeft, chosen)
        )
    }

    @Test
    fun `a submenu opened with the pointer still closes when the pointer moves on`() {
        var opened = false
        var moved = true

        UiThread.run {
            menuScene(isOpen = true, onChild = {}).use { scene ->
                clock.settle(scene)
                val rows = scene.textCenters()

                scene.sendPointerEvent(
                    PointerEventType.Move,
                    rows.getValue(PARENT)
                )

                clock.settle(scene)
                opened = CHILD in scene.texts()

                scene.sendPointerEvent(
                    PointerEventType.Move,
                    rows.getValue(SIBLING)
                )

                clock.settle(scene)
                moved = CHILD in scene.texts()
            }
        }

        assertEquals(
            true to false,
            opened to moved
        )
    }

    private fun ImageComposeScene.textCenters(): Map<String, Offset> = listOf(
        PARENT,
        SIBLING
    ).associateWith { text ->
        nodes()
            .first { node ->
                node
                    .config
                    .getOrNull(SemanticsProperties.Text)
                    ?.any { it.text == text } == true
            }.boundsInRoot
            .center
    }

    private fun menuScene(
        isOpen: Boolean = false,
        onChild: () -> Unit = {}
    ) = ImageComposeScene(WIDTH, HEIGHT, Density(1f)) {
        NotekeaTheme(false) {
            val state = remember {
                NotekeaContextMenuState().apply {
                    if (isOpen) open(byKeyboard = true)
                }
            }

            NotekeaContextMenuArea(
                listOf(
                    listOf(
                        NotekeaMenuItem(
                            PARENT,
                            {},
                            items = listOf(
                                listOf(
                                    NotekeaMenuItem(CHILD, onChild)
                                )
                            )
                        ),
                        NotekeaMenuItem(SIBLING, {})
                    )
                ),
                state = state
            ) { Box(Modifier.size(ANCHOR_DP.dp).focusable()) }
        }
    }

    private fun press(scene: ImageComposeScene, key: Key) {
        scene.sendKeyEvent(keyDown(key))
        scene.sendKeyEvent(keyUp(key))
        clock.settle(scene)
    }

    companion object {
        private const val ANCHOR_DP = 40
        private const val CHILD = "Plain text"
        private const val HEIGHT = 500
        private const val PARENT = "Code block"
        private const val SIBLING = "Quote"
        private const val TAB = "Arepas"
        private const val WIDTH = 700
    }
}
