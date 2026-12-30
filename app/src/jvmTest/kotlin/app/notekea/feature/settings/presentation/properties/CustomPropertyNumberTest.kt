package app.notekea.feature.settings.presentation.properties

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.notes.domain.properties.CustomProperty
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CustomPropertyNumberTest {
    @Test
    fun `a number's start value is one a note's property would take`() = runComposeUiTest {
        val intents = mutableListOf<PropertySettingsIntent>()

        setContent {
            NotekeaTheme(false) {
                CustomPropertyCard(CustomProperty(NAME, PropertyType.NUMBER, "1"), { intents += it })
            }
        }

        listOf("1e5", "NaN", "-2.5").forEach { typed ->
            onNode(hasSetTextAction()).requestFocus()
            onNode(hasSetTextAction()).performTextReplacement(typed)
            onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Enter) }
            waitForIdle()
        }

        assertEquals(listOf<PropertySettingsIntent>(PropertySettingsIntent.OnCustomStart(NAME, "-2.5")), intents)
    }

    private companion object {
        const val NAME = "servings"
    }
}
