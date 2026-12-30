package app.notekea.feature.tree.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.notes.domain.templates.DayNeighbors
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.clickDescription
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.EditorState
import app.notekea.feature.editor.presentation.view.EditorContent
import app.notekea.feature.tree.presentation.model.TreePreviewData
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import kotlin.test.Test
import kotlin.test.assertEquals

class DailyNoteScreenTest {
    @Test
    fun `today in the sidebar and the header's arrows ask for today and the day before, a missing side does nothing`() {
        val treeIntents = mutableListOf<VaultTreeIntent>()
        val editorIntents = mutableListOf<EditorIntent>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    DailyNoteWorkspace({ treeIntents += it }, { editorIntents += it })
                }
            }.use { scene ->
                scene.render(0L)

                scene.clickDescription("Today") {
                    scene.render(FRAME_NANOS)
                }

                listOf("Previous daily note", "Next daily note").forEachIndexed { index, arrow ->
                    scene.clickDescription(arrow) {
                        scene.render((index + 2) * FRAME_NANOS)
                    }
                }
            }
        }

        assertEquals(
            listOf<VaultTreeIntent>(VaultTreeIntent.OnTodayClick) to
                listOf<EditorIntent>(EditorIntent.OnDayStep(-1)),
            treeIntents.filter { it == VaultTreeIntent.OnTodayClick } to
                editorIntents.filterIsInstance<EditorIntent.OnDayStep>()
        )
    }

    @Composable
    private fun DailyNoteWorkspace(onTreeIntent: (VaultTreeIntent) -> Unit, onEditorIntent: (EditorIntent) -> Unit) {
        VaultTreeContent(
            TreePreviewData.state(),
            VAULT_NAME,
            onTreeIntent,
            SidebarRailActions()
        ) {
            EditorContent(
                EditorState(RelativePath(NOTE)),
                TextFieldState(BODY),
                PreviewPlatformConventions.linux,
                onEditorIntent,
                dayNeighbors = DayNeighbors(
                    CalendarDate(2026, 10, 22),
                    RelativePath(PREVIOUS),
                    null
                )
            )
        }
    }

    companion object {
        private const val BODY = "# Wednesday, 22 October 2026\n\nRainy day.\n"
        private const val FRAME_NANOS = 16_000_000L
        private const val HEIGHT = 560
        private const val NOTE = "Journal/2026-10-22.md"
        private const val PREVIOUS = "Journal/2026-10-21.md"
        private const val VAULT_NAME = "Personal Notes"
        private const val WIDTH = 1100
    }
}
