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

/** Where a new note goes: a folder of the vault, or a new folder named and placed inside one. */
@OptIn(ExperimentalTestApi::class)
class NotekeaFolderPickerTest {
    @Test
    fun `New folder asks its name and where it goes, and gives the new folder's path`() = runComposeUiTest {
        val chosen = mutableListOf<String>()

        setContent {
            NotekeaTheme(false) {
                NotekeaFolderPicker(
                    "",
                    listOf(NATURE, RECIPES),
                    LABELS,
                    { chosen += it }
                )
            }
        }

        onNodeWithText(LABELS.root).performClick()
        onNodeWithText(LABELS.newFolder).performClick()
        waitForIdle()
        onNode(matcher = hasSetTextAction()).performTextInput("Frogs")
        onNodeWithText(LABELS.root).performClick()
        onAllNodesWithText(NATURE).onLast().performClick()
        waitForIdle()

        assertEquals(
            "$NATURE/Frogs",
            chosen.last()
        )
    }

    private companion object {
        const val NATURE = "Nature"
        const val RECIPES = "Recipes"

        val LABELS = NotekeaFolderLabels(
            "Save in",
            "Vault root",
            "New folder…",
            "inside",
            "Folder name"
        )
    }
}
