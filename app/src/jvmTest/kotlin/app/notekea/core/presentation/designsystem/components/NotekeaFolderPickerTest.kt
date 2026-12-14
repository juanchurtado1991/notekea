package app.notekea.core.presentation.designsystem.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.presentation.designsystem.components.menus.NotekeaFolderLabels
import app.notekea.core.presentation.designsystem.components.menus.NotekeaFolderPicker
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** Where a new note goes: a folder of the vault, or a new folder named and placed inside one (the developer, 2026-12-14). */
@OptIn(ExperimentalTestApi::class)
class NotekeaFolderPickerTest {
    @Test
    fun `New folder asks its name and where it goes, and gives the new folder's path`() =
        runComposeUiTest {
            val chosen = mutableListOf<String>()

            setContent {
                NotekeaTheme(darkTheme = false) {
                    NotekeaFolderPicker(
                        folder = "",
                        folders = listOf(NATURE, RECIPES),
                        labels = LABELS,
                        onChoose = { chosen += it }
                    )
                }
            }

            onNodeWithText(text = LABELS.root).performClick()
            onNodeWithText(text = LABELS.newFolder).performClick()
            waitForIdle()
            onNode(matcher = hasSetTextAction()).performTextInput(text = "Frogs")
            onNodeWithText(text = LABELS.root).performClick()
            onAllNodesWithText(text = NATURE).onLast().performClick()
            waitForIdle()

            assertEquals(
                expected = "$NATURE/Frogs",
                actual = chosen.last()
            )
        }

    private companion object {
        const val NATURE = "Nature"
        const val RECIPES = "Recipes"

        val LABELS = NotekeaFolderLabels(
            label = "Save in",
            root = "Vault root",
            newFolder = "New folder…",
            inside = "inside",
            name = "Folder name"
        )
    }
}
