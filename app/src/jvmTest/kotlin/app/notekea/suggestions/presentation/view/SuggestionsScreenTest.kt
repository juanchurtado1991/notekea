package app.notekea.suggestions.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.Tip
import app.notekea.suggestions.presentation.SuggestionsIntent
import app.notekea.suggestions.presentation.SuggestionsState
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Suggestions tab: a card's buttons, the tip's, and "All caught up" with nothing found. */
@OptIn(ExperimentalTestApi::class)
class SuggestionsScreenTest {
    private val link = Suggestion.BrokenLink(
        path = RelativePath(value = "Recipes/Arepas.md"),
        line = 12,
        target = "Hogao",
        place = 0..5
    )

    @Test
    fun `a card says where it comes from, and its buttons ask for the action, a week's wait and never again`() =
        runComposeUiTest {
            val intents = mutableListOf<SuggestionsIntent>()

            setContent {
                NotekeaTheme(darkTheme = false) {
                    SuggestionsContent(
                        state = SuggestionsState(
                            suggestions = listOf(link),
                            tip = Tip.TAGS,
                            isLoading = false
                        ),
                        onIntent = { intents += it }
                    )
                }
            }

            onNodeWithText(text = "Arepas · line 12", substring = true).assertExists()
            onNodeWithText(text = "Create the note").performClick()
            onNodeWithText(text = "Not now").performClick()
            onNodeWithContentDescription(label = "Don't suggest this again").performClick()
            onNodeWithText(text = "Got it").performClick()

            assertEquals(
                expected = listOf(
                    SuggestionsIntent.OnAct(id = link.id),
                    SuggestionsIntent.OnSnooze(id = link.id),
                    SuggestionsIntent.OnDismiss(id = link.id),
                    SuggestionsIntent.OnTipDone
                ),
                actual = intents
            )
        }

    @Test
    fun `with nothing found the tab is all caught up`() = runComposeUiTest {
        setContent {
            NotekeaTheme(darkTheme = false) {
                SuggestionsContent(state = SuggestionsState(isLoading = false), onIntent = {})
            }
        }

        onNodeWithText(text = "All caught up").assertExists()
    }
}
