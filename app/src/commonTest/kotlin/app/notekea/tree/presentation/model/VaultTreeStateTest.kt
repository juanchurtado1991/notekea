package app.notekea.tree.presentation.model

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.tree.domain.TreeRow
import kotlin.test.Test
import kotlin.test.assertEquals

/** The tree's folders are neutral: the accent marks the folders on the way to the selected note. */
class VaultTreeStateTest {
    @Test
    fun `only the folders the selected note is inside hold the selection, not the folder selected itself`() {
        val paths =
            listOf("Recipes", "Recipes/Breakfast", "Recipes/Breakfast/Arepas.md", "Projects")

        val rows = (paths + "Recipe")
            .map { RelativePath(value = it) }
            .map { path ->
                if (path.isMarkdown) {
                    TreeRow.Note(path = path, depth = 0, modifiedAt = null)
                } else {
                    TreeRow.Folder(path = path, depth = 0, fileCount = 1, isExpanded = true)
                }
            }

        val holding = listOf("Recipes/Breakfast/Arepas.md", "Recipes", null).map { selected ->
            val state = VaultTreeState(
                vaultPath = "/vault",
                platformConventions = PreviewPlatformConventions.linux,
                selectedPath = selected?.let { RelativePath(value = it) }
            )

            rows.filter { state.holdsSelection(row = it) }.map { it.path.value }
        }

        assertEquals(
            expected = listOf(listOf("Recipes", "Recipes/Breakfast"), emptyList(), emptyList()),
            actual = holding
        )
    }
}
