package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSegment
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSegmentedControl
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolRail
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolRailItem
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.keyDown
import app.notekea.core.presentation.keyUp
import app.notekea.core.presentation.nodes
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tab walks what has no shortcut of its own: the rail's bottom buttons, a section header, the segments and a bookmark
 * row, each showing it has the keyboard. The rail's daily buttons and the tree's rows stay out of the way.
 */
class KeyboardReachScreenTest {
    private val clock = SceneClock()

    @Test
    fun `tab reaches the rail's bottom buttons, section headers, segments and bookmark rows`() {
        val reached = mutableListOf<String?>()

        UiThread.run {
            scene().use { scene ->
                clock.settle(scene)

                repeat(STOPS.size) {
                    scene.sendKeyEvent(keyDown(Key.Tab))
                    clock.settle(scene)
                    reached += scene.nodes().firstOrNull { it.isFocused() }?.name()
                }
            }
        }

        assertEquals(
            STOPS,
            reached.map { it.orEmpty() }
        )
    }

    @Test
    fun `enter folds a header that has the keyboard`() {
        var folds = 0

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    NotekeaSectionHeader(
                        HEADER,
                        onToggle = {
                            folds++
                        }
                    )
                }
            }.use { scene ->
                clock.settle(scene)
                scene.sendKeyEvent(keyDown(Key.Tab))
                clock.settle(scene)
                scene.sendKeyEvent(keyDown(Key.Enter))
                scene.sendKeyEvent(keyUp(Key.Enter))
                clock.settle(scene)
            }
        }

        assertEquals(1, folds)
    }

    private fun scene() = ImageComposeScene(
        WIDTH,
        HEIGHT,
        Density(1f)
    ) {
        NotekeaTheme(false) {
            Row {
                NotekeaToolRail(
                    listOf(
                        NotekeaToolRailItem(NotekeaIcons.Find, DAILY, {})
                    ),
                    RAIL,
                    bottomItems = listOf(
                        NotekeaToolRailItem(NotekeaIcons.Find, BOTTOM, {})
                    )
                )

                Column {
                    NotekeaSectionHeader(HEADER, onToggle = {})

                    NotekeaSegmentedControl(
                        listOf(
                            NotekeaSegment(icon = NotekeaIcons.Chat, label = SEGMENT)
                        ),
                        0,
                        {}
                    )

                    NotekeaTreeItem(
                        BOOKMARK,
                        1,
                        {},
                        null,
                        takesFocus = true
                    )

                    NotekeaTreeItem(TREE_ROW, 1, {}, null)
                }
            }
        }
    }

    private fun SemanticsNode.isFocused(): Boolean = config.getOrNull(SemanticsProperties.Focused) == true

    /** What the node says, from itself or the text it holds. */
    private fun SemanticsNode.name(): String? {
        val own = config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
            ?: config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text

        return own ?: children.firstNotNullOfOrNull { it.name() }
    }

    companion object {
        private const val BOOKMARK = "Roadmap"
        private const val BOTTOM = "Settings"
        private const val DAILY = "Search"
        private const val HEADER = "Bookmarks"
        private const val HEIGHT = 400
        private const val RAIL = "Tools"
        private const val SEGMENT = "Chat"
        private const val TREE_ROW = "Tree row"
        private const val WIDTH = 500
        private val STOPS = listOf(BOTTOM, HEADER, SEGMENT, BOOKMARK)
    }
}
