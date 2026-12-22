package app.notekea.suggestions.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaSectionHeader
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.suggestions_empty_message
import app.notekea.resources.suggestions_empty_title
import app.notekea.resources.suggestions_for_notes
import app.notekea.resources.suggestions_know
import app.notekea.resources.suggestions_loading
import app.notekea.resources.suggestions_progress
import app.notekea.resources.suggestions_tips_all
import app.notekea.resources.suggestions_tips_tomorrow
import app.notekea.suggestions.domain.ModelLook
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.Tip
import app.notekea.suggestions.presentation.SuggestionsIntent
import app.notekea.suggestions.presentation.SuggestionsState
import org.jetbrains.compose.resources.stringResource

private const val LIST_MAX_WIDTH_DP = 1080
private const val CARD_MIN_DP = 280
private const val CARD_DP = 144
private const val SUGGESTION = "suggestion"
private const val HEADER = "header"
private const val TIP = "tip"
private const val NOTES_HEADER = "notes"
private const val TIPS_HEADER = "tips"
private const val EMPTY = "empty"
private const val MODEL = "model"

// A header, the empty state, the model's row and the tip take the whole line above the cards.
private val WHOLE_LINE: LazyGridItemSpanScope.() -> GridItemSpan = {
    GridItemSpan(maxLineSpan)
}

/**
 * The Suggestions tab (`docs/suggestions.md`): first Get to know Notekea, one tip at a time with its progress; then
 * what was found in the notes, a grid of cards of one height, or "All caught up". Nothing here opens by itself.
 */
@Composable
fun SuggestionsContent(
    state: SuggestionsState,
    onIntent: (SuggestionsIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier.fillMaxSize(),
        Alignment.TopCenter
    ) {
        if (state.isLoading) {
            NotekeaProgressIndicator(
                stringResource(Res.string.suggestions_loading),
                Modifier.align(Alignment.Center)
            )

            return@Box
        }

        LazyVerticalGrid(
            GridCells.Adaptive(CARD_MIN_DP.dp),
            Modifier.widthIn(max = LIST_MAX_WIDTH_DP.dp).fillMaxWidth(),
            contentPadding = PaddingValues(NotekeaDimensions.SpacingL),
            horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingM),
            verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingM)
        ) {
            if (state.showsTips) tips(state.learnt, onIntent, state.tip)

            found(
                state.suggestions,
                onIntent,
                state.showsTips
            )

            val isModelOffered = state.hasModelQuestions || state.modelLook != ModelLook.READY
            if (isModelOffered) modelLook(state.modelLook, onIntent)
        }
    }
}

// Under the tips, the header keeps a section's room from them.
private fun LazyGridScope.found(
    suggestions: List<Suggestion>,
    onIntent: (SuggestionsIntent) -> Unit,
    isAfterTips: Boolean
) {
    item(NOTES_HEADER, WHOLE_LINE, HEADER) {
        val room = if (isAfterTips) NotekeaDimensions.SpacingL else 0.dp

        NotekeaSectionHeader(
            stringResource(Res.string.suggestions_for_notes),
            Modifier.padding(top = room),
            count = suggestions.size.takeIf { it > 0 }
        )
    }

    if (suggestions.isEmpty()) {
        item(EMPTY, WHOLE_LINE, EMPTY) {
            EmptyState(
                stringResource(Res.string.suggestions_empty_title),
                stringResource(Res.string.suggestions_empty_message),
                Modifier.fillMaxWidth()
            )
        }
    }

    items(
        suggestions,
        { it.id },
        contentType = { SUGGESTION }
    ) { suggestion ->
        SuggestionCard(
            suggestion,
            modifier = Modifier.height(CARD_DP.dp),
            onAct = { onIntent(SuggestionsIntent.OnAct(suggestion.id)) },
            onSnooze = { onIntent(SuggestionsIntent.OnSnooze(suggestion.id)) },
            onDismiss = { onIntent(SuggestionsIntent.OnDismiss(suggestion.id)) }
        )
    }
}

private fun LazyGridScope.modelLook(look: ModelLook, onIntent: (SuggestionsIntent) -> Unit) {
    item(MODEL, WHOLE_LINE, MODEL) {
        ModelLookRow(
            look,
            { onIntent(SuggestionsIntent.OnModelLook) }
        )
    }
}

private fun LazyGridScope.tips(learnt: Int, onIntent: (SuggestionsIntent) -> Unit, tip: Tip?) {
    item(TIPS_HEADER, WHOLE_LINE, HEADER) {
        val progress = stringResource(resource = Res.string.suggestions_progress, learnt, Tip.entries.size)

        val title = stringResource(Res.string.suggestions_know)

        NotekeaSectionHeader("$title · $progress")
    }

    item(TIP, WHOLE_LINE, TIP) {
        if (tip != null) {
            TipCard(
                tip,
                { onIntent(SuggestionsIntent.OnTipTry) },
                { onIntent(SuggestionsIntent.OnTipDone) }
            )
        } else {
            val isAll = learnt >= Tip.entries.size

            val words = if (isAll) {
                Res.string.suggestions_tips_all
            } else {
                Res.string.suggestions_tips_tomorrow
            }

            Text(
                stringResource(words),
                Modifier.padding(NotekeaDimensions.SpacingS),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview
@Composable
private fun SuggestionsContentPreview() {
    val path = RelativePath("Recipes/Arepas.md")

    NotekeaPreviewThemes {
        SuggestionsContent(
            SuggestionsState(
                listOf(
                    Suggestion.BrokenLink(
                        path,
                        12,
                        "Hogao",
                        0..5
                    ),
                    Suggestion.Duplicate(
                        path,
                        RelativePath("Recipes/Arepas (Copy 1).md")
                    )
                ),
                Tip.LINK_NOTES,
                3,
                isLoading = false
            ),
            {}
        )
    }
}

@Preview
@Composable
private fun SuggestionsContentEmptyPreview() {
    NotekeaPreviewThemes {
        SuggestionsContent(SuggestionsState(isLoading = false), {})
    }
}
