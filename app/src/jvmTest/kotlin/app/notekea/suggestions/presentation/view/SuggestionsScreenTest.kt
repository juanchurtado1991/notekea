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
        RelativePath("Recipes/Arepas.md"),
        12,
        "Hogao",
        0..5
    )

    @Test
    fun `a card says where it comes from, and its buttons ask for the action, a week's wait and never again`() =
        runComposeUiTest {
            val intents = mutableListOf<SuggestionsIntent>()

            setContent {
                NotekeaTheme(false) {
                    SuggestionsContent(
                        SuggestionsState(
                            listOf(link),
                            Tip.TAGS,
                            isLoading = false
                        ),
                        { intents += it }
                    )
                }
            }

            onNodeWithText("Arepas · line 12", true).assertExists()
            onNodeWithText("Create the note").performClick()
            onNodeWithText("Not now").performClick()
            onNodeWithContentDescription("Don't suggest this again").performClick()
            onNodeWithText("Got it").performClick()

            assertEquals(
                listOf(
                    SuggestionsIntent.OnAct(link.id),
                    SuggestionsIntent.OnSnooze(link.id),
                    SuggestionsIntent.OnDismiss(link.id),
                    SuggestionsIntent.OnTipDone
                ),
                intents
            )
        }

    @Test
    fun `with nothing found the tab is all caught up`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                SuggestionsContent(SuggestionsState(isLoading = false), {})
            }
        }

        onNodeWithText("All caught up").assertExists()
    }
}
