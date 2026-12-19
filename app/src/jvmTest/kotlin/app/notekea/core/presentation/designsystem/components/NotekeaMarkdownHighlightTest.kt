package app.notekea.core.presentation.designsystem.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.presentation.designsystem.components.markdown.NotekeaMarkdown
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** `==highlighted==` words in a drawn note. */
@OptIn(ExperimentalTestApi::class)
class NotekeaMarkdownHighlightTest {
    @Test
    fun `highlighted words are drawn on the theme's color, without their marks`() =
        runComposeUiTest {
            var background = Color.Unspecified

            setContent {
                NotekeaTheme(darkTheme = false) {
                    background = MaterialTheme.colorScheme.secondaryContainer
                    NotekeaMarkdown(content = "Use ==fresh corn== today")
                }
            }

            val shown = onNodeWithText(text = "Use fresh corn today")
                .fetchSemanticsNode()
                .config[SemanticsProperties.Text]
                .first()

            val marked = shown.spanStyles.filter { it.item.background == background }

            assertEquals(
                expected = listOf("fresh corn"),
                actual = marked.map { shown.text.substring(it.start, it.end) }
            )
        }
}
