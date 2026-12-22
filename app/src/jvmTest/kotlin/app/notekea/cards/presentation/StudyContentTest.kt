package app.notekea.cards.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.cards.domain.CardChoices
import app.notekea.cards.domain.FolderDeck
import app.notekea.cards.domain.ProposedCard
import app.notekea.cards.domain.StudyCard
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class StudyContentTest {
    // Auto-Test 4.6-03, 2026-11-13: the option clicked took the focus and lost it, and Enter went nowhere.
    @Test
    fun `an option clicked, Enter goes to the next card`() = runComposeUiTest {
        val intents = mutableListOf<StudyIntent>()

        var state by mutableStateOf(
            StudyState(
                false,
                listOf(
                    StudyCard(
                        RelativePath("Rivers.md"),
                        4,
                        "Longest river of Portugal",
                        "Tagus"
                    )
                ),
                ShownCard(
                    choices = CardChoices(
                        listOf("Douro", "Tagus", "Minho", "Sado"),
                        1
                    )
                )
            )
        )

        fun handle(intent: StudyIntent) {
            intents += intent

            if (intent is StudyIntent.OnChoose) {
                state = state.copy(shown = state.shown.copy(chosen = intent.index, isAnswerShown = true))
            }
        }

        setContent {
            NotekeaTheme(false) {
                StudyContent(
                    state,
                    { handle(it) }
                )
            }
        }

        onNodeWithText("Tagus").performClick()
        waitForIdle()
        onRoot().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()

        assertEquals(
            listOf(StudyIntent.OnChoose(1), StudyIntent.OnNext),
            intents
        )
    }

    // The code review of 2026-12-14: a deck chip clicked took the focus, and Space pressed the chip again.
    @Test
    fun `a deck chip clicked, Space still shows the answer`() = runComposeUiTest {
        val intents = mutableListOf<StudyIntent>()

        val state = StudyState(
            false,
            listOf(
                StudyCard(
                    RelativePath("kmp/Rivers.md"),
                    4,
                    "Longest river of Portugal",
                    "Tagus"
                )
            ),
            decks = listOf(
                FolderDeck(RelativePath("kmp"), 1),
                FolderDeck(RelativePath("contracts"), 0)
            ),
            allDue = 1
        )

        setContent {
            NotekeaTheme(false) {
                StudyContent(
                    state,
                    { intents += it }
                )
            }
        }

        onNodeWithText("kmp").performClick()
        waitForIdle()
        onRoot().performKeyInput { pressKey(Key.Spacebar) }
        waitForIdle()

        assertEquals(
            listOf(
                StudyIntent.OnDeckChoose(RelativePath("kmp")),
                StudyIntent.OnReveal
            ),
            intents
        )
    }

    // Design A of 2026-11-26: the sentence a card comes from under its answer, and a chip when the note dropped it.
    @Test
    fun `a card's sentence shows under its answer, and the note changed when it no longer says it`() =
        runComposeUiTest {
            val card = StudyCard(
                RelativePath("Lisbon trip.md"),
                4,
                "Which tram climbs to Alfama?",
                "Line 28",
                source = "The 28 tram climbs to Alfama.",
                isOutdated = true
            )

            var state by mutableStateOf(
                StudyState(false, listOf(card))
            )

            setContent {
                NotekeaTheme(false) { StudyContent(state, {}) }
            }

            val hidden = onAllNodesWithText("“The 28 tram climbs to Alfama.”")
                .fetchSemanticsNodes()
                .size

            state = state.copy(shown = ShownCard(true))
            waitForIdle()

            onNodeWithText("“The 28 tram climbs to Alfama.”").assertExists()
            onNodeWithText("From the note").assertExists()
            onNodeWithText("Note changed").assertExists()
            onNodeWithText("The note no longer says this. Check the card before you grade it.").assertExists()

            assertEquals(0, hidden)
        }

    // Plan step 4, 2026-11-26: a hard card offers a new wording in its sentence's box, shown beside it, chosen or not.
    @Test
    fun `a hard card offers to be written anew, and the new wording shows with its choice`() = runComposeUiTest {
        val card = StudyCard(
            RelativePath("Lisbon trip.md"),
            4,
            "Which tram climbs to Alfama?",
            "Line 28",
            CalendarDate(2026, 11, 26),
            1,
            170,
            "The 28 tram climbs to Alfama."
        )

        val intents = mutableListOf<StudyIntent>()

        var state by mutableStateOf(
            StudyState(false, listOf(card), ShownCard(true))
        )

        setContent {
            NotekeaTheme(false) {
                StudyContent(
                    state,
                    { intents += it }
                )
            }
        }

        onNodeWithText("This card has been hard for you.").assertExists()
        onNodeWithText("Write it anew").performClick()

        state = state.copy(
            shown = ShownCard(
                true,
                rewrite = ProposedCard(
                    "Which tram goes up to Alfama?",
                    "The 28",
                    "The 28 tram climbs to Alfama."
                )
            )
        )

        waitForIdle()

        onNodeWithText("New version").assertExists()
        onNodeWithText("Which tram goes up to Alfama?").assertExists()
        onNodeWithText("Use the new one").performClick()
        onNodeWithText("Keep this one").performClick()

        assertEquals(
            listOf(
                StudyIntent.OnRewrite,
                StudyIntent.OnUseRewrite,
                StudyIntent.OnKeepCard
            ),
            intents
        )
    }
}
