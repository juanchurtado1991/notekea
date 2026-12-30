package app.notekea.feature.tree.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.feature.tree.domain.tree.TreeRow
import kotlin.test.Test
import kotlin.test.assertEquals

class VaultTreeStateTest {
    @Test
    fun `only the folders the selected note is inside hold the selection, not the folder selected itself`() {
        val paths = listOf("Recipes", "Recipes/Breakfast", "Recipes/Breakfast/Arepas.md", "Projects")

        val rows = (paths + "Recipe")
            .map { RelativePath(it) }
            .map { path ->
                if (path.isMarkdown) {
                    TreeRow.Note(path, 0, null)
                } else {
                    TreeRow.Folder(path, 0, 1, true)
                }
            }

        val holding = listOf("Recipes/Breakfast/Arepas.md", "Recipes", null).map { selected ->
            val state = VaultTreeState(
                "/vault",
                PreviewPlatformConventions.linux,
                selectedPath = selected?.let { RelativePath(it) }
            )

            rows.filter { state.holdsSelection(it) }.map { it.path.value }
        }

        assertEquals(listOf(listOf("Recipes", "Recipes/Breakfast"), emptyList(), emptyList()), holding)
    }
}
