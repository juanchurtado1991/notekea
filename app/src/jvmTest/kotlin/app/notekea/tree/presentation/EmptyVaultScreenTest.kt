package app.notekea.tree.presentation

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import app.notekea.tree.presentation.view.SidebarRailActions
import app.notekea.tree.presentation.view.VaultTreeContent
import kotlin.test.Test
import kotlin.test.assertEquals

/** A person's report of 2026-12-04: in a vault with nothing in it, there was no row to right-click for a folder. */
class EmptyVaultScreenTest {
    @Test
    fun `an empty vault offers a new note and a new folder`() {
        val intents = mutableListOf<VaultTreeIntent>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(density = 1f)) {
                NotekeaTheme(darkTheme = false) {
                    VaultTreeContent(
                        state = VaultTreeState(
                            vaultPath = "/vault",
                            platformConventions = PreviewPlatformConventions.linux,
                            isLoading = false
                        ),
                        vaultName = "Empty Vault",
                        onIntent = { intents += it },
                        rail = SidebarRailActions()
                    ) {}
                }
            }.use { scene ->
                scene.render(nanoTime = 0L)

                listOf(NEW_NOTE, NEW_FOLDER).forEachIndexed { index, text ->
                    val frame = FRAME_NANOS * (index + 1)
                    scene.clickText(text = text) { scene.render(nanoTime = frame) }
                }
            }
        }

        assertEquals(
            expected = listOf(
                VaultTreeIntent.OnNewNoteClick(baseName = "Untitled"),
                VaultTreeIntent.OnNewFolderClick(baseName = "Untitled folder")
            ),
            actual = intents.filter {
                it is VaultTreeIntent.OnNewNoteClick || it is VaultTreeIntent.OnNewFolderClick
            }
        )
    }

    private companion object {
        const val FRAME_NANOS = 16_000_000L
        const val HEIGHT = 700
        const val NEW_FOLDER = "New folder"
        const val NEW_NOTE = "New note"
        const val WIDTH = 1000
    }
}
