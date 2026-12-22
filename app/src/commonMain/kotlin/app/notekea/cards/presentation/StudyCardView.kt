package app.notekea.cards.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.cards.domain.CardAnswer
import app.notekea.cards.domain.CardChoices
import app.notekea.cards.domain.StudyCard
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.ChoiceState
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaCard
import app.notekea.core.presentation.designsystem.components.NotekeaChip
import app.notekea.core.presentation.designsystem.components.NotekeaChoiceRow
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressBar
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSkeletonRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.study_changed
import app.notekea.resources.study_continue
import app.notekea.resources.study_easy
import app.notekea.resources.study_good
import app.notekea.resources.study_hard
import app.notekea.resources.study_making
import app.notekea.resources.study_open_note
import app.notekea.resources.study_outdated
import app.notekea.resources.study_position
import app.notekea.resources.study_progress_label
import app.notekea.resources.study_right
import app.notekea.resources.study_show
import app.notekea.resources.study_source
import app.notekea.resources.study_wrong
import org.jetbrains.compose.resources.stringResource

private val SKELETON_WIDTHS = listOf(0.7f, 0.55f, 0.8f, 0.6f)
private const val PREVIEW_WIDTH_DP = 560
private const val WARNING_ALPHA = 0.18f

private val PREVIEW_CARD = StudyCard(
    RelativePath("Lisbon trip.md"),
    4,
    "Which tram climbs to Alfama?",
    "Line 28",
    source = "The 28 tram climbs from Baixa up to Alfama, past the cathedral.",
    isOutdated = true
)

/**
 * A card in the middle of the Study tab: its deck and place in the sitting
 * over a progress bar, its question, then its options, or its answer on request when it has none.
 */
@Composable
internal fun StudyCardView(state: StudyState, card: StudyCard, onIntent: (StudyIntent) -> Unit) {
    val shown = state.shown

    Header(
        card.note.nameWithoutExtension,
        state.position,
        state.sitting,
        card.isOutdated
    )

    NotekeaCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(NotekeaDimensions.SpacingXl),
            Arrangement.spacedBy(NotekeaDimensions.SpacingL),
            Alignment.CenterHorizontally
        ) {
            Text(
                card.question,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )

            val choices = shown.choices

            when {
                choices != null -> {
                    Options(
                        choices,
                        shown.chosen,
                        { onIntent(StudyIntent.OnChoose(it)) }
                    )
                }

                shown.isMakingChoices && !shown.isAnswerShown -> {
                    Making()
                }

                shown.isAnswerShown -> {
                    HorizontalDivider()

                    Text(
                        card.answer,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                }
            }

            val source = card.source

            if (shown.isAnswerShown && source != null) {
                Source(source, card.isOutdated) {
                    if (card.isStruggling && !card.isOutdated) {
                        CardRewrite(
                            shown.isRewriting,
                            shown.isRewriteFailed,
                            { onIntent(StudyIntent.OnRewrite) },
                            { onIntent(StudyIntent.OnUseRewrite) },
                            { onIntent(StudyIntent.OnKeepCard) },
                            shown.rewrite
                        )
                    }
                }
            }
        }
    }

    Buttons(shown, onIntent)
}

@Composable
private fun Header(deck: String, position: Int, sitting: Int, isOutdated: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        Row(
            Modifier.fillMaxWidth(),
            Arrangement.spacedBy(NotekeaDimensions.SpacingS),
            Alignment.CenterVertically
        ) {
            Text(
                deck,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isOutdated) {
                NotekeaChip(
                    stringResource(Res.string.study_changed),
                    containerColor = NotekeaColors.warning.copy(WARNING_ALPHA)
                )
            }

            Spacer(Modifier.weight(1f))

            Text(
                stringResource(Res.string.study_position, position, sitting),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        NotekeaProgressBar(
            stringResource(Res.string.study_progress_label),
            (position - 1).toFloat() / sitting.coerceAtLeast(1),
            Modifier.fillMaxWidth()
        )
    }
}

// The note's sentence the card was made from, under its answer, a word
// when the note no longer writes it, and what a hard card offers ([below]).
@Composable
private fun Source(sentence: String, isOutdated: Boolean, below: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small
            ).padding(NotekeaDimensions.SpacingM),
        Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
    ) {
        Text(
            stringResource(Res.string.study_source),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            "“$sentence”",
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic
        )

        if (isOutdated) {
            Text(
                stringResource(Res.string.study_outdated),
                style = MaterialTheme.typography.bodySmall,
                color = NotekeaColors.warning
            )
        }

        below()
    }
}

@Composable
private fun Options(choices: CardChoices, chosen: Int?, onChoose: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        choices.options.forEachIndexed { index, option ->
            NotekeaChoiceRow(
                "${'A' + index}",
                option,
                ChoiceState.of(index, choices.correct, chosen),
                { onChoose(index) }
            )
        }

        if (chosen != null) {
            val isRight = choices.isCorrect(chosen)

            val said = if (isRight) {
                stringResource(Res.string.study_right)
            } else {
                stringResource(Res.string.study_wrong, choices.options[choices.correct])
            }

            val color = if (isRight) NotekeaColors.success else MaterialTheme.colorScheme.error

            Text(
                said,
                Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium,
                color = color,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun Making() {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        SKELETON_WIDTHS.forEach { NotekeaSkeletonRow(it) }

        Text(
            stringResource(Res.string.study_making),
            Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun Buttons(shown: ShownCard, onIntent: (StudyIntent) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        Arrangement.spacedBy(
            NotekeaDimensions.SpacingS,
            Alignment.CenterHorizontally
        )
    ) {
        when {
            shown.chosen != null -> {
                NotekeaButton(
                    stringResource(Res.string.study_continue),
                    { onIntent(StudyIntent.OnNext) },
                    shortcutHint = "Enter"
                )
            }

            shown.choices != null -> {}

            shown.isAnswerShown -> {
                Grades(onIntent)
            }

            else -> {
                NotekeaButton(
                    stringResource(Res.string.study_show),
                    { onIntent(StudyIntent.OnReveal) },
                    shortcutHint = "Space"
                )
            }
        }

        NotekeaButton(
            stringResource(Res.string.study_open_note),
            { onIntent(StudyIntent.OnOpenNote) },
            style = NotekeaButtonStyle.TEXT
        )
    }
}

@Composable
private fun Grades(onIntent: (StudyIntent) -> Unit) {
    NotekeaButton(
        stringResource(Res.string.study_hard),
        { onIntent(StudyIntent.OnAnswer(CardAnswer.HARD)) },
        style = NotekeaButtonStyle.SECONDARY,
        shortcutHint = "1"
    )

    NotekeaButton(
        stringResource(Res.string.study_good),
        { onIntent(StudyIntent.OnAnswer(CardAnswer.GOOD)) },
        shortcutHint = "2"
    )

    NotekeaButton(
        stringResource(Res.string.study_easy),
        { onIntent(StudyIntent.OnAnswer(CardAnswer.EASY)) },
        style = NotekeaButtonStyle.SECONDARY,
        shortcutHint = "3"
    )
}

@Preview
@Composable
private fun StudyCardViewPreview() {
    NotekeaPreviewThemes {
        Column(
            Modifier.width(PREVIEW_WIDTH_DP.dp),
            Arrangement.spacedBy(NotekeaDimensions.SpacingL)
        ) {
            StudyCardView(
                StudyState(
                    false,
                    listOf(PREVIEW_CARD),
                    ShownCard(isMakingChoices = true)
                ),
                PREVIEW_CARD,
                {}
            )
        }
    }
}
