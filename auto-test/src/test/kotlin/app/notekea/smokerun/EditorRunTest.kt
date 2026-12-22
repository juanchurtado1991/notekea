package app.notekea.smokerun

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.compose.ui.text.TextRange
import kotlin.test.Test

/**
 * Automated smoke runs of the editor: typing saved to the file, a task checked with its shortcut, the outline beside
 * the note (in its margin or from its toolbar button) and a toolbar format, on a copy of the Sample Vault.
 */
@OptIn(ExperimentalTestApi::class)
class EditorRunTest {
    @Test
    fun `typing in a note is saved to its file once typing pauses`() = smokeRun(
        "editor-typing"
    ) { app ->
        openVault(app, SAMPLE_VAULT, HOME)
        openNote(PANCAKES, PANCAKES_TEXT)
        editor(textPart = PANCAKES_TEXT).performTextInputSelection(TextRange(0))
        editor(textPart = PANCAKES_TEXT).performTextInput(TYPED)
        waitForFile(app, PANCAKES_FILE, TYPED)
    }

    @Test
    fun `mod+enter checks the task on the cursor line, and the file says so`() = smokeRun(
        "editor-tasks"
    ) { app ->
        openVault(app, SAMPLE_VAULT, HOME)

        openNote(TASKS, OPEN_TASK)

        editor(
            textPart = OPEN_TASK
        ).performTextInputSelection(TextRange(TASKS_LINE_OFFSET))

        pressShortcut(Key.Enter)

        waitForFile(app, TASKS_FILE, CHECKED_TASK)
    }

    @Test
    fun `the outline lists the note's headings beside it`() = smokeRun(
        "editor-outline"
    ) { app ->
        openVault(app, SAMPLE_VAULT, HOME)
        openNote(AREPAS, INGREDIENTS)

        // A narrow pane shows the outline as a toolbar button, a wide one in the note's margin.
        val button = hasContentDescription(OUTLINE)
        val list = hasContentDescription(OUTLINE_LIST)

        waitUntilAtLeastOneExists(button or list)

        if (onAllNodes(list).fetchSemanticsNodes().isEmpty()) {
            onNode(button).performClick()
        }

        waitUntilAtLeastOneExists(
            hasText(text = STEPS) and hasAnyAncestor(list)
        )
    }

    @Test
    fun `bold from the toolbar wraps the selection, saved like typing`() = smokeRun(
        "editor-toolbar"
    ) { app ->
        openVault(app, SAMPLE_VAULT, HOME)

        openNote(PANCAKES, PANCAKES_TEXT)

        val start = PANCAKES_BODY.indexOf(FLOUR)

        editor(textPart = PANCAKES_TEXT).performTextInputSelection(
            TextRange(
                start,
                start + FLOUR.length
            )
        )

        onNode(hasContentDescription(BOLD)).performClick()

        waitForFile(app, PANCAKES_FILE, BOLD_FLOUR)
    }

    companion object {
        private const val AREPAS = "Arepas"
        private const val BOLD = "Bold"
        private const val BOLD_FLOUR = "**Flour**"
        private const val CHECKED_TASK = "- [x] An open task"
        private const val FLOUR = "Flour"
        private const val HOME = "Home"
        private const val INGREDIENTS = "Ingredients"
        private const val OPEN_TASK = "- [ ] An open task"
        private const val OUTLINE = "Outline"
        private const val OUTLINE_LIST = "Headings of this note"
        private const val PANCAKES = "Pancakes"
        private const val PANCAKES_BODY = "# Pancakes\n\nFlour, milk, an egg and a pinch of salt."
        private const val PANCAKES_FILE = "Recipes/Pancakes.md"
        private const val PANCAKES_TEXT = "Rest the batter"
        private const val STEPS = "Steps"
        private const val TASKS = "Tasks"
        private const val TASKS_FILE = "Guides/Tasks.md"
        private const val TASKS_LINE_OFFSET = 12
        private const val TYPED = "Smoke run was here. "
    }
}
