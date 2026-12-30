package app.notekea.feature.connections.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.feature.connections.presentation.mentions.NoteMentionsIntent
import app.notekea.feature.connections.presentation.mentions.NoteMentionsState
import app.notekea.feature.connections.presentation.mentions.mentionItems
import app.notekea.feature.connections.presentation.related.RelatedNotesIntent
import app.notekea.feature.connections.presentation.related.RelatedNotesState
import app.notekea.feature.connections.presentation.related.relatedItems

internal const val FOOT_LINE_KEY = "foot-line"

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

    item(FOOT_LINE_KEY, FOOT_LINE_KEY) {
        page {
            HorizontalDivider(
                Modifier.padding(horizontal = NotekeaDimensions.SpacingM),
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }

    listOf(true, false).forEach { isLinked ->
        mentionItems(
            mentions,
            isLinked,
            onMentionsIntent,
            actions,
            page
        )
    }

    relatedItems(related, onRelatedIntent, actions, page)
}
