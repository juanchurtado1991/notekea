package app.notekea.feature.tree.presentation.filepreview

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.NaturalNameComparator
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.files.VaultTree
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.clickText
import app.notekea.feature.tree.domain.tree.FlattenTreeUseCase
import app.notekea.feature.tree.domain.tree.TreePreferences
import app.notekea.feature.tree.domain.tree.TreeSort
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import app.notekea.feature.tree.presentation.model.VaultTreeState
import app.notekea.feature.tree.presentation.view.SidebarRailActions
import app.notekea.feature.tree.presentation.view.VaultTreeContent
import kotlin.test.Test
import kotlin.test.assertEquals

class TreeFilesScreenTest {
    @Test
    fun `a file row selects the file, whose picture offers to open it or show it in the file manager`() {
        val intents = mutableListOf<VaultTreeIntent>()

        UiThread.run {
            ImageComposeScene(
                width = WINDOW_WIDTH,
                height = WINDOW_HEIGHT,
                density = Density(DENSITY)
            ) {
                NotekeaTheme(true) {
                    VaultTreeContent(
                        state(),
                        VAULT_NAME,
                        { intents += it },
                        SidebarRailActions()
                    ) {
                        PlatePreview({ intents += it })
                    }
                }
            }.use { scene ->
                scene.render(0L)

                scene.clickText(MENU.name) { scene.render(FRAME_NANOS) }

                listOf(OPEN, REVEAL).forEachIndexed { index, text ->
                    val frame = FRAME_NANOS * (index + 2)
                    scene.clickText(text) { scene.render(frame) }
                }
            }
        }

        assertEquals(
            listOf(
                VaultTreeIntent.OnRowClick(MENU),
                VaultTreeIntent.OnFileOpen(PLATE),
                VaultTreeIntent.OnRevealRequest(PLATE)
            ),
            intents.filter {
                it is VaultTreeIntent.OnRowClick ||
                    it is VaultTreeIntent.OnFileOpen ||
                    it is VaultTreeIntent.OnRevealRequest
            }
        )
    }

    @Composable
    private fun PlatePreview(onIntent: (VaultTreeIntent) -> Unit) {
        FileDetails(
            FilePreview(
                file(PLATE),
                ImageBitmap(
                    IMAGE_WIDTH,
                    IMAGE_HEIGHT,
                    ImageBitmapConfig.Argb8888
                )
            ),
            PreviewPlatformConventions.linux,
            onIntent
        )
    }

    private fun state(): VaultTreeState {
        val tree = VaultTree.EMPTY
            .withNote(note = NoteEntry(file(WELCOME), NoteMetadata.NONE))
            .withAttachment(file = file(PLATE))
            .withAttachment(file(MENU))

        val expanded = setOf(RelativePath(ATTACHMENTS))

        return VaultTreeState(
            VAULT_PATH,
            PreviewPlatformConventions.linux,
            false,
            tree,
            FlattenTreeUseCase(naturalNameComparator = NaturalNameComparator())(
                tree,
                expanded,
                TreeSort.NAME
            ),
            TreePreferences(expanded, TreeSort.NAME),
            selectedPath = PLATE
        )
    }

    private fun file(path: RelativePath): NoteFile = NoteFile(
        path,
        null,
        null
    )

    companion object {
        private const val ATTACHMENTS = "attachments"
        private const val DENSITY = 1f
        private const val FRAME_NANOS = 16_000_000L
        private const val IMAGE_HEIGHT = 240
        private const val IMAGE_WIDTH = 480
        private const val OPEN = "Open with its app"
        private const val REVEAL = "Show in Files"
        private const val VAULT_NAME = "Playground Vault"
        private const val VAULT_PATH = "/home/ana/Playground Vault"
        private const val WINDOW_HEIGHT = 800
        private const val WINDOW_WIDTH = 1_300
        private val MENU = RelativePath("attachments/Weekly menu.pdf")
        private val PLATE = RelativePath("attachments/Arepas plate.png")
        private val WELCOME = RelativePath("Welcome.md")
    }
}
