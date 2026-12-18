package app.notekea.editor.presentation.properties

import androidx.compose.ui.input.key.Key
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
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.model.PropertyIntent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The properties as chips (design A, 2026-12-18): a checkbox is ticked on its chip, a click opens the chip's row to
 * edit or remove it, a date is picked on its calendar, and Add property's menu (design C) shows what is left.
 */
@OptIn(ExperimentalTestApi::class)
class PropertiesScreenTest {
    private val intents = mutableListOf<EditorIntent>()

    private fun ComposeUiTest.showProperties() = setContent {
        NotekeaTheme(darkTheme = false) {
            PropertiesView(
                state = EditorState(
                    notePath = RelativePath(value = NOTE),
                    properties = FrontmatterReader().read(header = HEADER_TEXT),
                    today = COOKED_TODAY
                ),
                onIntent = { intents += it }
            )
        }
    }

    private fun propertyIntents() = intents.filterIsInstance<PropertyIntent>()

    @Test
    fun `each property shows as a chip with its value, and a checkbox is ticked on it`() =
        runComposeUiTest {
            showProperties()

            listOf("#recipe, #venezuelan", "Tested", "4", "Oct 27, 2026", "Abuela").forEach {
                onNodeWithText(text = it, substring = true).assertExists()
            }

            onNodeWithContentDescription(label = "favorite").performClick()

            assertEquals(
                expected = listOf<PropertyIntent>(
                    PropertyIntent.OnValueChange(
                        key = "favorite",
                        value = PropertyValue.Checkbox(isChecked = false)
                    )
                ),
                actual = propertyIntents()
            )
        }

    @Test
    fun `a chip opens its row, where a list item is removed`() = runComposeUiTest {
        showProperties()

        onNodeWithText(text = "tags").performClick()

        onAllNodesWithContentDescription(
            label = "Remove",
            useUnmergedTree = true
        ).onFirst().performClick()

        assertEquals(
            expected = listOf<PropertyIntent>(
                PropertyIntent.OnValueChange(
                    key = "tags",
                    value = PropertyValue.Items(items = listOf("venezuelan"))
                )
            ),
            actual = propertyIntents()
        )
    }

    @Test
    fun `a text typed in a chip's row is saved with Enter, and the row removes the property`() =
        runComposeUiTest {
            showProperties()

            onNodeWithText(text = "course").performClick()

            onNode(
                matcher = hasSetTextAction() and hasText(text = "Tested", substring = true)
            ).apply {
                performClick()
                performTextInput(text = TYPED)
                performKeyInput { pressKey(key = Key.Enter) }
            }

            onNodeWithContentDescription(label = "Remove property").performClick()

            assertEquals(
                expected = listOf(
                    PropertyIntent.OnValueChange(
                        key = "course",
                        value = PropertyValue.Text(text = "Tested$TYPED")
                    ),
                    PropertyIntent.OnRemove(key = "course")
                ),
                actual = propertyIntents()
            )
        }

    @Test
    fun `after Enter in a field, Esc closes the chip's row`() = runComposeUiTest {
        showProperties()

        onNodeWithText(text = "course").performClick()

        onNode(matcher = hasSetTextAction() and hasText(text = "Tested")).apply {
            performClick()
            performKeyInput { pressKey(key = Key.Enter) }
        }

        onAllNodes(matcher = isFocused()).onLast().performKeyInput { pressKey(key = Key.Escape) }

        onAllNodesWithContentDescription(label = "Remove property")
            .assertCountEquals(expectedSize = 0)
    }

    @Test
    fun `a date chip's calendar picks a day`() = runComposeUiTest {
        showProperties()

        onNodeWithText(text = "cooked").performClick()
        onNodeWithContentDescription(label = "Choose a date").performClick()
        onNodeWithText(text = "14").performClick()

        assertEquals(
            expected = listOf<PropertyIntent>(
                PropertyIntent.OnValueChange(
                    key = "cooked",
                    value = PropertyValue.Date(
                        date = CalendarDate(year = 2026, month = 10, day = 14)
                    )
                )
            ),
            actual = propertyIntents()
        )
    }

    @Test
    fun `Add property's menu shows the source`() = runComposeUiTest {
        showProperties()

        onNodeWithText(text = "Add property").performClick()
        onNodeWithText(text = "Show source").performClick()

        assertEquals(
            expected = listOf<PropertyIntent>(PropertyIntent.OnSourceToggle),
            actual = propertyIntents()
        )
    }

    @Test
    fun `Add property's menu leaves out what the note has, under a title`() = runComposeUiTest {
        showProperties()
        onNodeWithText(text = "Add property").performClick()
        onNodeWithText(text = "Notekea").assertIsDisplayed()
        onNodeWithText(text = "Due date").assertIsDisplayed()
        onNodeWithText(text = "New property in Settings…").assertIsDisplayed()
        onAllNodesWithText(text = "Tags").assertCountEquals(expectedSize = 0)
    }

    private companion object {
        const val HEADER_TEXT =
            "---\ntags: [recipe, venezuelan]\ncourse: Tested\nservings: 4\nfavorite: true\n" +
                "cooked: 2026-10-27\nsource:\n  book: Abuela\n---\n"
        const val NOTE = "Recipes/Arepas.md"
        const val TYPED = "!"
        val COOKED_TODAY = CalendarDate(year = 2026, month = 10, day = 27)
    }
}
