package app.notekea.core.designsystem.components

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
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.ui.SceneClock
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.headlessScene
import app.notekea.core.ui.keyDown
import app.notekea.core.ui.nodes
import app.notekea.feature.connections.presentation.ConnectionActions
import app.notekea.feature.connections.presentation.related.RelatedNotesState
import app.notekea.feature.connections.presentation.related.relatedItems
import app.notekea.feature.editor.presentation.model.EditorPreviewData
import app.notekea.feature.editor.presentation.model.EditorState
import app.notekea.feature.editor.presentation.properties.PropertiesView
import kotlin.test.Test
import kotlin.test.assertEquals

class RowFocusAndRolesScreenTest {
    private val clock = SceneClock()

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
            headlessScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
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
                                    listOf(NoteProperty(COURSE, PropertyValue.Text(LINKED)))
                                )
                            ),
                            {}
                        )
                    }
                }
            }.use { scene ->
                clock.settle(scene)

                buttons = scene.nodes().count {
                    it.config.getOrNull(SemanticsProperties.Role) == Role.Button
                }
            }
        }

        assertEquals(4, buttons)
    }

    @Test
    fun `a checkbox says its state`() {
        val said = mutableListOf<String?>()

        UiThread.run {
            listOf(true, false).forEach { checked ->
                headlessScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                    NotekeaTheme(false) {
                        NotekeaCheckbox(checked, {}, ACTION)
                    }
                }.use { scene ->
                    clock.settle(scene)

                    said +=
                        scene.nodes().firstNotNullOf {
                            it.config.getOrNull(SemanticsProperties.StateDescription)
                        }
                }
            }
        }

        assertEquals(listOf<String?>("checked", "not checked"), said)
    }

    private fun edgePixelFocusedAt(
        text: String,
        tabs: Int,
        content: @Composable () -> Unit
    ): Boolean {
        var primary = Color.Unspecified
        var isPrimary = false

        UiThread.run {
            headlessScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    val color = MaterialTheme.colorScheme.primary
                    SideEffect { primary = color }
                    content()
                }
            }.use { scene ->
                clock.settle(scene)

                repeat(tabs) {
                    scene.sendKeyEvent(keyDown(Key.Tab))
                    clock.settle(scene)
                }

                val row = scene
                    .nodes()
                    .first { node ->
                        node
                            .config
                            .getOrNull(SemanticsProperties.Text)
                            ?.any { it.text == text } == true
                    }.boundsInRoot

                isPrimary = scene.pixelAt(position = Offset(0f, row.center.y)) == primary.toArgb()
            }
        }

        return isPrimary
    }

    private fun ImageComposeScene.pixelAt(position: Offset): Int {
        val pixels = IntArray(1)

        clock.render(this).toComposeImageBitmap().readPixels(
            pixels,
            position.x.toInt(),
            position.y.toInt(),
            1,
            1
        )

        return pixels.single()
    }

    companion object {
        private const val COURSE = "course"
        private const val ACTION = "Find a note"
        private const val HEIGHT = 300
        private const val LINKED = "Weekly menu"
        private const val WIDTH = 320
    }
}
