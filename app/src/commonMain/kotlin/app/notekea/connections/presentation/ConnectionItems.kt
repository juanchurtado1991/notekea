package app.notekea.connections.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

internal const val FOOT_LINE_KEY = "foot-line"

/**
 * A note's connections under a line that ends it: "Linked from" and "Mentioned without a link" ([mentions]), then
 * "Related" ([related]); nothing at all, not even the line, when none has anything to show.
 */
internal fun LazyListScope.connectionItems(
    related: RelatedNotesState,
    mentions: NoteMentionsState,
    onRelatedIntent: (RelatedNotesIntent) -> Unit,
    onMentionsIntent: (NoteMentionsIntent) -> Unit,
    actions: ConnectionActions,
    page: @Composable (content: @Composable () -> Unit) -> Unit
) {
    val isEmpty =
        !mentions.showsLinked &&
            !mentions.showsUnlinked &&
            !related.isShown

    if (isEmpty) return

    item(key = FOOT_LINE_KEY, contentType = FOOT_LINE_KEY) {
        page {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = NotekeaDimensions.SpacingM),
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }

    listOf(true, false).forEach { isLinked ->
        mentionItems(
            state = mentions,
            isLinked = isLinked,
            onIntent = onMentionsIntent,
            actions = actions,
            page = page
        )
    }

    relatedItems(state = related, onIntent = onRelatedIntent, actions = actions, page = page)
}
