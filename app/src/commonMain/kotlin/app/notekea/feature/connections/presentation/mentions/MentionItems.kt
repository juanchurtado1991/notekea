package app.notekea.feature.connections.presentation.mentions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.NotekeaIconButton
import app.notekea.core.designsystem.components.NotekeaPassageRow
import app.notekea.core.designsystem.components.focusBorder
import app.notekea.core.designsystem.theme.LocalNoteLooks
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.notes.domain.mentions.NoteMention
import app.notekea.feature.connections.presentation.ConnectionActions
import app.notekea.feature.connections.presentation.ConnectionMenu
import app.notekea.feature.connections.presentation.ConnectionsHeader
import app.notekea.feature.connections.presentation.ConnectionsMuted
import app.notekea.feature.connections.presentation.connectionAction
import app.notekea.resources.Res
import app.notekea.resources.connections_linked_from
import app.notekea.resources.connections_mentioned
import app.notekea.resources.mentions_count
import app.notekea.resources.mentions_failed
import app.notekea.resources.mentions_link
import app.notekea.resources.mentions_link_failed
import app.notekea.resources.related_open_beside
import app.notekea.resources.tree_retry
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val PILL_HEIGHT_DP = 22
private const val PILL_ICON_DP = 12
private const val PILL_GAP_DP = 4

fun LazyListScope.mentionItems(
    state: NoteMentionsState,
    isLinked: Boolean,
    onIntent: (NoteMentionsIntent) -> Unit,
    actions: ConnectionActions,
    page: @Composable (content: @Composable () -> Unit) -> Unit
) {
    val isShown = if (isLinked) state.showsLinked else state.showsUnlinked
    if (!isShown) return
    val mentions = if (isLinked) state.mentions.linked else state.mentions.unlinked
    val prefix = if (isLinked) LINKED_PREFIX else UNLINKED_PREFIX
    val isFailed = isLinked && state.searchFailed
    val linkFailed = state.linkFailed.takeUnless { isLinked }

    item(prefix + HEADER_ITEM, HEADER_ITEM) {
        page {
            val title = if (isLinked) {
                Res.string.connections_linked_from
            } else {
                Res.string.connections_mentioned
            }

            ConnectionsHeader(stringResource(title), mentions.size.takeIf { it > 0 })

            linkFailed?.let {
                ConnectionsMuted(stringResource(Res.string.mentions_link_failed, it.nameWithoutExtension))
            }

            if (isFailed) MentionsFailed({ onIntent(NoteMentionsIntent.OnRetry) })
        }
    }

    items(
        mentions,
        {
            prefix + it.source.value
        },
        { MENTION_ITEM }
    ) { mention ->
        page {
            MentionRow(
                mention,
                isLinked,
                onIntent,
                actions
            )
        }
    }
}

@Composable
private fun MentionsFailed(onRetry: () -> Unit) {
    ConnectionsMuted(stringResource(Res.string.mentions_failed))

    NotekeaButton(
        stringResource(Res.string.tree_retry),
        onRetry,
        Modifier.padding(horizontal = NotekeaDimensions.SpacingS),
        NotekeaButtonStyle.TEXT
    )
}

@Composable
private fun MentionRow(
    mention: NoteMention,
    isLinked: Boolean,
    onIntent: (NoteMentionsIntent) -> Unit,
    actions: ConnectionActions
) {
    val source = mention.source
    val looks = LocalNoteLooks.current

    val onReveal = { actions.onReveal(source, mention.range) }

    val onBeside = { actions.onOpenBeside(source) }

    val onLink = { onIntent(NoteMentionsIntent.OnLink(mention)) }

    val beside = stringResource(Res.string.related_open_beside)

    val rowAction = if (isLinked) {
        connectionAction(beside, onBeside)
    } else {
        connectionAction(stringResource(Res.string.mentions_link), onLink)
    }

    ConnectionMenu(onReveal, onBeside) {
        NotekeaPassageRow(
            source.nameWithoutExtension,
            subtitleOf(mention),
            mention.passage,
            listOf(mention.highlight),
            looks.iconOf(source.value),
            onReveal,
            showsActions = !isLinked,
            accessibilityActions = listOf(rowAction)
        ) {
            if (isLinked) {
                NotekeaIconButton(NotekeaIcons.SidePanel, beside, onBeside)
            } else {
                LinkButton(onLink)
            }
        }
    }
}

@Composable
private fun subtitleOf(mention: NoteMention): String {
    val times = if (mention.count > 1) {
        pluralStringResource(Res.plurals.mentions_count, mention.count, mention.count)
    } else {
        ""
    }

    return listOf(mention.source.folder.value, times)
        .filter { it.isNotEmpty() }
        .joinToString(SUBTITLE_SEPARATOR)
}

@Composable
private fun LinkButton(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small

    Row(
        Modifier
            .height(height = PILL_HEIGHT_DP.dp)
            .clip(shape = shape)
            .focusBorder(color = colors.onPrimary, shape = shape)
            .background(color = colors.primary)
            .clickable(role = Role.Button, onClick = onClick)
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .padding(horizontal = NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            NotekeaIcons.NoteLink,
            null,
            Modifier.size(PILL_ICON_DP.dp),
            colors.onPrimary
        )

        Spacer(Modifier.width(PILL_GAP_DP.dp))

        Text(
            stringResource(Res.string.mentions_link),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onPrimary
        )
    }
}

private const val HEADER_ITEM = "mentions-header"
private const val LINKED_PREFIX = "linked-from:"
private const val MENTION_ITEM = "mention"
private const val UNLINKED_PREFIX = "mentioned:"
private const val SUBTITLE_SEPARATOR = " · "
