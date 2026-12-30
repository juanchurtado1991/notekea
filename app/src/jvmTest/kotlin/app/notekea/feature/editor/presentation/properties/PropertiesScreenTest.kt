package app.notekea.feature.editor.presentation.properties

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.EditorState
import app.notekea.feature.editor.presentation.model.PropertyIntent
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PropertiesScreenTest {
    private val intents = mutableListOf<EditorIntent>()

    private fun ComposeUiTest.showProperties(header: String = HEADER_TEXT) = setContent {
        NotekeaTheme(false) {
            PropertiesView(
                EditorState(
                    RelativePath(NOTE),
                    properties = FrontmatterReader().read(header),
                    today = COOKED_TODAY
                ),
                { intents += it }
            )
        }
    }

    private fun propertyIntents() = intents.filterIsInstance<PropertyIntent>().map {
        if (it is PropertyIntent.OnFormEdit) it.edit else it
    }

    @Test
    fun `each property shows as a chip with its value, and a checkbox is ticked on it`() = runComposeUiTest {
        showProperties()

        listOf("#recipe, #venezuelan", "Tested", "4", "Oct 27, 2026", "Abuela").forEach {
            onNodeWithText(it, true).assertExists()
        }

        onNodeWithContentDescription("favorite").performClick()

        assertEquals(
            listOf<PropertyIntent>(PropertyIntent.OnValueChange("favorite", PropertyValue.Checkbox(false))),
            propertyIntents()
        )
    }

    @Test
    fun `a chip opens its row, where a list item is removed`() = runComposeUiTest {
        showProperties()

        onNodeWithText("tags").performClick()

        onAllNodesWithContentDescription("Remove", useUnmergedTree = true).onFirst().performClick()

        assertEquals(
            listOf<PropertyIntent>(PropertyIntent.OnValueChange("tags", PropertyValue.Items(listOf("venezuelan")))),
            propertyIntents()
        )
    }

    @Test
    fun `a text typed in a chip's row is saved with Enter, and the row removes the property`() = runComposeUiTest {
        showProperties()

        onNodeWithText("course").performClick()

        onNode(matcher = hasSetTextAction() and hasText("Tested", true)).apply {
            performClick()
            performTextInput(TYPED)
            performKeyInput { pressKey(Key.Enter) }
        }

        onNodeWithContentDescription("Remove property").performClick()

        assertEquals(
            listOf(
                PropertyIntent.OnValueChange("course", PropertyValue.Text("Tested$TYPED")),
                PropertyIntent.OnRemove("course")
            ),
            propertyIntents()
        )
    }

    @Test
    fun `after Enter in a field, Esc closes the chip's row`() = runComposeUiTest {
        showProperties()

        onNodeWithText("course").performClick()

        onNode(matcher = hasSetTextAction() and hasText("Tested")).apply {
            performClick()
            performKeyInput { pressKey(Key.Enter) }
        }

        onAllNodes(matcher = isFocused()).onLast().performKeyInput { pressKey(Key.Escape) }

        onAllNodesWithContentDescription(label = "Remove property")
            .assertCountEquals(0)
    }

    @Test
    fun `a chip's row is used from the keyboard, its status and its remove button too`() = runComposeUiTest {
        showProperties("---\nstatus: doing\n---\n")
        onNodeWithText("status").performClick()

        val reached = List(TAB_STOPS) {
            onAllNodes(isFocused()).onLast().performKeyInput { pressKey(Key.Tab) }
            waitForIdle()

            onAllNodes(isFocused())
                .fetchSemanticsNodes()
                .last()
                .config
        }

        assertEquals(
            listOf(true, true),
            listOf(
                reached.any { it.getOrNull(SemanticsProperties.Role) == Role.DropdownList },
                reached.any { it.getOrNull(SemanticsProperties.ContentDescription) == listOf("Remove property") }
            )
        )
    }

    @Test
    fun `a date chip's calendar picks a day`() = runComposeUiTest {
        showProperties()

        onNodeWithText("cooked").performClick()
        onNodeWithContentDescription("Choose a date").performClick()
        onNodeWithText("14").performClick()

        assertEquals(
            listOf<PropertyIntent>(
                PropertyIntent.OnValueChange("cooked", PropertyValue.Date(CalendarDate(2026, 10, 14)))
            ),
            propertyIntents()
        )
    }

    @Test
    fun `Add property's menu shows the source`() = runComposeUiTest {
        showProperties()

        onNodeWithText("Add property").performClick()
        onNodeWithText("Show source").performClick()

        assertEquals(listOf<PropertyIntent>(PropertyIntent.OnSourceToggle), propertyIntents())
    }

    @Test
    fun `Add property's menu leaves out what the note has, under a title`() = runComposeUiTest {
        showProperties()
        onNodeWithText("Add property").performClick()
        onNodeWithText("Notekea").assertIsDisplayed()
        onNodeWithText("Due date").assertIsDisplayed()
        onNodeWithText("New property in Settings…").assertIsDisplayed()
        onAllNodesWithText(text = "Tags").assertCountEquals(0)
    }

    @Test
    fun `Add property's menu leaves out tags the note writes under tag`() = runComposeUiTest {
        showProperties("---\ntag: recipe\n---\n")
        onNodeWithText("Add property").performClick()
        onNodeWithText("Due date").assertIsDisplayed()
        onAllNodesWithText(text = "Tags").assertCountEquals(0)
    }

    private companion object {
        const val HEADER_TEXT = "---\ntags: [recipe, venezuelan]\ncourse: Tested\nservings: 4\nfavorite: true\n" +
            "cooked: 2026-10-27\nsource:\n  book: Abuela\n---\n"
        const val NOTE = "Recipes/Arepas.md"
        const val TAB_STOPS = 4
        const val TYPED = "!"
        val COOKED_TODAY = CalendarDate(2026, 10, 27)
    }
}
