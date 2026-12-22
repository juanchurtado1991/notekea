package app.notekea.tree.presentation.filepreview

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.tree.domain.FlattenTreeUseCase
import app.notekea.tree.domain.TreePreferences
import app.notekea.tree.domain.TreeSort
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import app.notekea.tree.presentation.view.SidebarRailActions
import app.notekea.tree.presentation.view.VaultTreeContent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The tree lists every file, so the attachments folder never looks empty: files that are not notes are rows of
 * their own, and a selected picture shows beside the tree with Open with its app and Show in Files.
 */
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

                // The row by its name, wherever the sidebar's headers put it.
                scene.clickText(MENU.name) { scene.render(FRAME_NANOS) }

                // The buttons by their words, wherever the layout puts them.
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

    /** The picture's tab beside the tree, as the tabs show a file. */
    @Composable
    private fun PlatePreview(onIntent: (VaultTreeIntent) -> Unit) {
        FileDetails(
            FilePreview(
                file(PLATE),
                AttachmentKind.IMAGE,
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
            .withNote(
                note = NoteEntry(file(WELCOME), NoteMetadata.NONE)
            ).withAttachment(file = file(PLATE))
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
