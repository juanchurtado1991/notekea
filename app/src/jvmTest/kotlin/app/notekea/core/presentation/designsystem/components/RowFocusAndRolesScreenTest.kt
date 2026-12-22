package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.connections.presentation.ConnectionActions
import app.notekea.connections.presentation.RelatedNotesState
import app.notekea.connections.presentation.relatedItems
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.keyDown
import app.notekea.core.presentation.nodes
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.properties.PropertiesView
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Rows with a click show the focus border when Tab reaches them, read in pixels at their left edge; chevrons and
 * property chips are read as buttons, and a checkbox says its state from the resources.
 */
class RowFocusAndRolesScreenTest {
    private var frame = 0L

    @Test
    fun `an action row draws the focus border`() {
        val pixel = edgePixelFocusedAt(ACTION, 1) {
            NotekeaActionRow(
                NotekeaIcons.Find,
                ACTION,
                emptyList(),
                {}
            )
        }

        assertEquals(true, pixel)
    }

    @Test
    fun `an already linked row draws the focus border`() {
        val pixel = edgePixelFocusedAt(LINKED, 2) {
            LazyColumn {
                relatedItems(
                    RelatedNotesState(
                        // An error keeps Related shown without rows, so the second Tab reaches the linked row.
                        error = IndexRunError.Index,
                        linked = listOf(RelativePath("$LINKED.md")),
                        isLinkedOpen = true,
                        isIndexReady = true
                    ),
                    {},
                    ConnectionActions(
                        {},
                        { _, _ -> },
                        {},
                        {}
                    ),
                    { it() }
                )
            }
        }

        assertEquals(true, pixel)
    }

    @Test
    fun `a tree chevron and a property's chip are read as buttons`() {
        var buttons = 0

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    Column {
                        NotekeaTreeItem(
                            LINKED,
                            0,
                            {},
                            null,
                            isExpanded = false,
                            onToggleExpanded = {}
                        )

                        PropertiesView(
                            EditorState(
                                EditorPreviewData.path,
                                properties = FrontmatterContent.Properties(
                                    listOf(
                                        NoteProperty(
                                            COURSE,
                                            PropertyValue.Text(LINKED)
                                        )
                                    )
                                )
                            ),
                            {}
                        )
                    }
                }
            }.use { scene ->
                settle(scene)

                buttons = scene.nodes().count {
                    it.config.getOrNull(SemanticsProperties.Role) == Role.Button
                }
            }
        }

        // The row, its chevron, the property's chip and Add property.
        assertEquals(4, buttons)
    }

    @Test
    fun `a checkbox says its state`() {
        val said = mutableListOf<String?>()

        UiThread.run {
            listOf(true, false).forEach { checked ->
                ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                    NotekeaTheme(false) {
                        NotekeaCheckbox(checked, {}, ACTION)
                    }
                }.use { scene ->
                    settle(scene)

                    said +=
                        scene.nodes().firstNotNullOf {
                            it.config.getOrNull(SemanticsProperties.StateDescription)
                        }
                }
            }
        }

        assertEquals(
            listOf<String?>("checked", "not checked"),
            said
        )
    }

    /**
     * Whether, after [tabs] presses of Tab, the left edge of the row showing [text] is in the theme's primary color.
     */
    private fun edgePixelFocusedAt(
        text: String,
        tabs: Int,
        content: @Composable () -> Unit
    ): Boolean {
        var primary = Color.Unspecified
        var isPrimary = false

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    val color = MaterialTheme.colorScheme.primary
                    SideEffect { primary = color }
                    content()
                }
            }.use { scene ->
                settle(scene)

                repeat(tabs) {
                    scene.sendKeyEvent(keyDown(Key.Tab))
                    settle(scene)
                }

                val row = scene
                    .nodes()
                    .first { node ->
                        node
                            .config
                            .getOrNull(SemanticsProperties.Text)
                            ?.any { it.text == text } == true
                    }.boundsInRoot

                isPrimary = scene.pixelAt(
                    position = Offset(0f, row.center.y)
                ) == primary.toArgb()
            }
        }

        return isPrimary
    }

    private fun ImageComposeScene.pixelAt(position: Offset): Int {
        val pixels = IntArray(1)

        render(nanoTime = (frame++) * FRAME_NANOS).toComposeImageBitmap().readPixels(
            pixels,
            position.x.toInt(),
            position.y.toInt(),
            1,
            1
        )

        return pixels.single()
    }

    private fun settle(scene: ImageComposeScene) {
        repeat(SETTLE_FRAMES) { scene.render((frame++) * FRAME_NANOS) }
    }

    companion object {
        private const val COURSE = "course"
        private const val ACTION = "Find a note"
        private const val FRAME_NANOS = 16_000_000L
        private const val HEIGHT = 300
        private const val LINKED = "Weekly menu"
        private const val SETTLE_FRAMES = 4
        private const val WIDTH = 320
    }
}
