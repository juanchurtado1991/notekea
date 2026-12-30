package app.notekea.feature.cards.presentation

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.ui.text.readableDate
import app.notekea.feature.cards.domain.making.CardChoices
import app.notekea.feature.cards.domain.study.CardAnswer
import app.notekea.feature.cards.domain.study.StudyCard
import app.notekea.resources.Res
import app.notekea.resources.study_done
import app.notekea.resources.study_empty
import app.notekea.resources.study_failed
import app.notekea.resources.study_next
import app.notekea.resources.study_title
import org.jetbrains.compose.resources.stringResource

private const val CARD_MAX_WIDTH_DP = 620
private val ANSWER_KEYS = mapOf(Key.One to CardAnswer.HARD, Key.Two to CardAnswer.GOOD, Key.Three to CardAnswer.EASY)
private val CHOICE_KEYS = listOf(Key.One, Key.Two, Key.Three, Key.Four)
private val NEXT_KEYS = setOf(Key.Enter, Key.NumPadEnter, Key.Spacebar)

@Composable
fun StudyContent(
    state: StudyState,
    onIntent: (StudyIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val focus = remember { FocusRequester() }

    LaunchedEffect(state.current, state.shown.choices, state.shown.chosen) {
        runCatching { focus.requestFocus() }
    }

    Box(
        modifier
            .fillMaxSize()
            .focusRequester(focusRequester = focus)
            .focusable()
            .onKeyEvent { event ->
                val isDown = event.type == KeyEventType.KeyDown
                isDown && keyOf(event.key, state, onIntent)
            },
        Alignment.TopCenter
    ) {
        Column(
            Modifier
                .widthIn(max = CARD_MAX_WIDTH_DP.dp)
                .padding(NotekeaDimensions.SpacingXl),
            Arrangement.spacedBy(NotekeaDimensions.SpacingL)
        ) {
            Text(stringResource(Res.string.study_title), style = MaterialTheme.typography.titleLarge)

            if (state.decks.size > 1) {
                StudyDeckChips(
                    state.decks,
                    state.allDue,
                    { onIntent(StudyIntent.OnDeckChoose(it)) },
                    state.deck
                )
            }

            if (state.hasFailed) {
                NotekeaMutedText(stringResource(Res.string.study_failed), style = MaterialTheme.typography.bodyMedium)
            }

            val current = state.current

            when {
                state.isLoading -> {}

                current != null -> {
                    StudyCardView(state, current, onIntent)
                }

                else -> {
                    NotekeaMutedText(emptyText(state), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun emptyText(state: StudyState): String {
    val next = state.nextDate

    return when {
        state.total == 0 -> {
            stringResource(Res.string.study_empty)
        }

        next != null -> {
            stringResource(
                Res.string.study_next,
                state.reviewed,
                readableDate(next)
            )
        }

        else -> {
            stringResource(resource = Res.string.study_done, state.reviewed)
        }
    }
}

private fun keyOf(key: Key, state: StudyState, onIntent: (StudyIntent) -> Unit): Boolean {
    val intent = when {
        state.current == null -> {
            null
        }

        state.shown.chosen != null -> {
            StudyIntent.OnNext.takeIf {
                key in NEXT_KEYS
            }
        }

        state.shown.choices != null -> {
            CHOICE_KEYS
                .indexOf(element = key)
                .takeIf { it >= 0 }
                ?.let { StudyIntent.OnChoose(it) }
        }

        state.shown.isAnswerShown -> {
            ANSWER_KEYS[key]?.let { StudyIntent.OnAnswer(it) }
        }

        key == Key.Spacebar -> {
            StudyIntent.OnReveal
        }

        else -> {
            null
        }
    } ?: return false

    onIntent(intent)

    return true
}

@Preview
@Composable
private fun StudyContentPreview() {
    NotekeaPreviewThemes {
        StudyContent(
            StudyState(
                false,
                listOf(
                    StudyCard(
                        RelativePath("Lisbon trip.md"),
                        4,
                        "Which tram climbs to Alfama?",
                        "Line 28"
                    )
                ),
                ShownCard(
                    true,
                    CardChoices(listOf("Line 15", "Line 28", "Line 12", "Line 24"), 1),
                    2
                ),
                2,
                6
            ),
            {}
        )
    }
}
