package app.notekea.suggestions.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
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
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.Tip
import app.notekea.suggestions.presentation.ModelLook
import app.notekea.suggestions.presentation.SuggestionsIntent
import app.notekea.suggestions.presentation.SuggestionsState
import org.jetbrains.compose.resources.stringResource

private const val LIST_MAX_WIDTH_DP = 640
private const val SUGGESTION = "suggestion"
private const val HEADER = "header"
private const val TIP = "tip"
private const val NOTES_HEADER = "notes"
private const val TIPS_HEADER = "tips"
private const val EMPTY = "empty"
private const val MODEL = "model"

/**
 * The Suggestions tab (`docs/suggestions.md`): first what was found in the notes, a card each, or "All caught up";
 * then Get to know Notekea, one tip at a time with its progress in its title. Nothing here opens by itself.
 */
@Composable
fun SuggestionsContent(
    state: SuggestionsState,
    onIntent: (SuggestionsIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (state.isLoading) {
            NotekeaProgressIndicator(
                label = stringResource(resource = Res.string.suggestions_loading),
                modifier = Modifier.align(alignment = Alignment.Center)
            )

            return@Box
        }

        LazyColumn(
            modifier = Modifier.widthIn(max = LIST_MAX_WIDTH_DP.dp).fillMaxWidth(),
            contentPadding = PaddingValues(all = NotekeaDimensions.SpacingL),
            verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
        ) {
            found(suggestions = state.suggestions, onIntent = onIntent)
            val isModelOffered = state.hasModelQuestions || state.modelLook != ModelLook.READY
            if (isModelOffered) modelLook(look = state.modelLook, onIntent = onIntent)
            if (state.showsTips) tips(learnt = state.learnt, onIntent = onIntent, tip = state.tip)
        }
    }
}

private fun LazyListScope.found(
    suggestions: List<Suggestion>,
    onIntent: (SuggestionsIntent) -> Unit
) {
    item(key = NOTES_HEADER, contentType = HEADER) {
        NotekeaSectionHeader(
            title = stringResource(resource = Res.string.suggestions_for_notes),
            count = suggestions.size.takeIf { it > 0 }
        )
    }

    if (suggestions.isEmpty()) {
        item(key = EMPTY, contentType = EMPTY) {
            EmptyState(
                title = stringResource(resource = Res.string.suggestions_empty_title),
                message = stringResource(resource = Res.string.suggestions_empty_message),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    items(
        items = suggestions,
        key = { it.id },
        contentType = { SUGGESTION }
    ) { suggestion ->
        SuggestionCard(
            suggestion = suggestion,
            onAct = { onIntent(SuggestionsIntent.OnAct(id = suggestion.id)) },
            onSnooze = { onIntent(SuggestionsIntent.OnSnooze(id = suggestion.id)) },
            onDismiss = { onIntent(SuggestionsIntent.OnDismiss(id = suggestion.id)) }
        )
    }
}

private fun LazyListScope.modelLook(look: ModelLook, onIntent: (SuggestionsIntent) -> Unit) {
    item(key = MODEL, contentType = MODEL) {
        ModelLookRow(
            look = look,
            onLook = { onIntent(SuggestionsIntent.OnModelLook) }
        )
    }
}

private fun LazyListScope.tips(learnt: Int, onIntent: (SuggestionsIntent) -> Unit, tip: Tip?) {
    item(key = TIPS_HEADER, contentType = HEADER) {
        val progress =
            stringResource(resource = Res.string.suggestions_progress, learnt, Tip.entries.size)

        val title = stringResource(resource = Res.string.suggestions_know)

        NotekeaSectionHeader(
            title = "$title · $progress",
            modifier = Modifier.padding(top = NotekeaDimensions.SpacingL)
        )
    }

    item(key = TIP, contentType = TIP) {
        if (tip != null) {
            TipCard(
                tip = tip,
                onTry = { onIntent(SuggestionsIntent.OnTipTry) },
                onDone = { onIntent(SuggestionsIntent.OnTipDone) }
            )
        } else {
            val isAll = learnt >= Tip.entries.size

            val words = if (isAll) {
                Res.string.suggestions_tips_all
            } else {
                Res.string.suggestions_tips_tomorrow
            }

            Text(
                text = stringResource(resource = words),
                modifier = Modifier.padding(all = NotekeaDimensions.SpacingS),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview
@Composable
private fun SuggestionsContentPreview() {
    val path = RelativePath(value = "Recipes/Arepas.md")

    NotekeaPreviewThemes {
        SuggestionsContent(
            state = SuggestionsState(
                suggestions = listOf(
                    Suggestion.BrokenLink(
                        path = path,
                        line = 12,
                        target = "Hogao",
                        place = 0..5
                    ),
                    Suggestion.Duplicate(
                        path = path,
                        copy = RelativePath(value = "Recipes/Arepas (Copy 1).md")
                    )
                ),
                tip = Tip.LINK_NOTES,
                learnt = 3,
                isLoading = false
            ),
            onIntent = {}
        )
    }
}

@Preview
@Composable
private fun SuggestionsContentEmptyPreview() {
    NotekeaPreviewThemes {
        SuggestionsContent(state = SuggestionsState(isLoading = false), onIntent = {})
    }
}
