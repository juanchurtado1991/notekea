package app.notekea.connections.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.notes.domain.index.PassageSnippet
import app.notekea.core.notes.domain.index.RelatedNote
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.NotekeaPassageRow
import app.notekea.core.presentation.designsystem.components.NotekeaSectionHeader
import app.notekea.core.presentation.designsystem.components.focusBorder
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.LocalNoteLooks
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.connections_related
import app.notekea.resources.related_error_index
import app.notekea.resources.related_error_model
import app.notekea.resources.related_insert_link
import app.notekea.resources.related_linked
import app.notekea.resources.related_open_beside
import org.jetbrains.compose.resources.stringResource

/**
 * At the note's foot, "Related": a row per note related by meaning (name, folder, the passage that matched) with Open
 * to the side and Insert link on hover, a click opening it; or the error that keeps them from showing; then "Already
 * linked", folded unless opened. Left out while it has neither; [page] draws each item at the page's width.
 */
fun LazyListScope.relatedItems(
    state: RelatedNotesState,
    onIntent: (RelatedNotesIntent) -> Unit,
    actions: ConnectionActions,
    page: @Composable (content: @Composable () -> Unit) -> Unit
) {
    if (state.related.isEmpty() && state.error == null) return

    item(key = HEADER_ITEM, contentType = HEADER_ITEM) {
        page {
            Spacer(modifier = Modifier.height(height = NotekeaDimensions.SpacingL))

            NotekeaSectionHeader(
                title = stringResource(resource = Res.string.connections_related),
                count = state.related.size.takeIf { it > 0 }
            )

            errorText(error = state.error)?.let { ConnectionsMuted(text = it) }
        }
    }

    items(
        items = state.related,
        key = { RELATED_PREFIX + it.path.value },
        contentType = { RELATED_ITEM }
    ) { page { RelatedRow(note = it, actions = actions) } }

    linkedItems(state = state, onIntent = onIntent, actions = actions, page = page)
}

/** Why the related notes cannot show: the search model or the index failed. */
@Composable
private fun errorText(error: IndexRunError?): String? = when (error) {
    IndexRunError.Model -> stringResource(Res.string.related_error_model)
    IndexRunError.Index -> stringResource(Res.string.related_error_index)
    null -> null
}

@Composable
private fun RelatedRow(note: RelatedNote, actions: ConnectionActions) {
    val path = note.path
    val looks = LocalNoteLooks.current
    val beside = stringResource(Res.string.related_open_beside)
    val insertLink = stringResource(Res.string.related_insert_link)

    ConnectionMenu(
        onOpen = { actions.onOpen(path) },
        onOpenBeside = { actions.onOpenBeside(path) }
    ) {
        NotekeaPassageRow(
            title = path.nameWithoutExtension,
            subtitle = folderOf(path = path),
            text = note.snippet.text,
            highlights = note.snippet.keywords,
            icon = looks.iconOf(path = path.value),
            onClick = { actions.onOpen(path) },
            accessibilityActions = listOf(
                connectionAction(label = beside) { actions.onOpenBeside(path) },
                connectionAction(label = insertLink) { actions.onInsertLink(path) }
            )
        ) {
            NotekeaIconButton(
                icon = NotekeaIcons.SidePanel,
                label = beside,
                onClick = { actions.onOpenBeside(path) }
            )

            NotekeaIconButton(
                icon = NotekeaIcons.NoteLink,
                label = insertLink,
                onClick = { actions.onInsertLink(path) }
            )
        }
    }
}

/** "Already linked", folded unless opened: the notes the open note links, each opening on a click. */
private fun LazyListScope.linkedItems(
    state: RelatedNotesState,
    onIntent: (RelatedNotesIntent) -> Unit,
    actions: ConnectionActions,
    page: @Composable (content: @Composable () -> Unit) -> Unit
) {
    if (state.linked.isEmpty()) return

    item(key = LINKED_HEADER_ITEM, contentType = LINKED_HEADER_ITEM) {
        page {
            NotekeaSectionHeader(
                title = stringResource(Res.string.related_linked),
                isOpen = state.isLinkedOpen,
                onToggle = { onIntent(RelatedNotesIntent.OnLinkedToggle) },
                count = state.linked.size
            )
        }
    }

    if (!state.isLinkedOpen) return

    items(
        items = state.linked,
        key = {
            LINKED_KEY_PREFIX + it.value
        },
        contentType = { LINKED_ITEM }
    ) { path ->
        page { LinkedRow(path = path, actions = actions) }
    }
}

@Composable
private fun LinkedRow(path: RelativePath, actions: ConnectionActions) {
    ConnectionMenu(
        onOpen = { actions.onOpen(path) },
        onOpenBeside = { actions.onOpenBeside(path) }
    ) {
        Text(
            text = path.nameWithoutExtension,
            modifier = Modifier
                .fillMaxWidth()
                .focusBorder(
                    color = MaterialTheme.colorScheme.primary,
                    shape = MaterialTheme.shapes.small
                )
                .clickable(role = Role.Button) { actions.onOpen(path) }
                .pointerHoverIcon(icon = PointerIcon.Hand)
                .padding(
                    horizontal = NotekeaDimensions.SpacingM,
                    vertical = NotekeaDimensions.SpacingXs
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Preview
@Composable
private fun RelatedItemsPreview() {
    val snippet = PassageSnippet(
        text = PREVIEW_TEXT,
        highlight = 0..PREVIEW_TEXT.lastIndex
    )

    val state = RelatedNotesState(
        related = listOf(
            RelatedNote(
                path = RelativePath(value = PREVIEW_NOTE),
                score = 1f,
                snippet = snippet
            )
        ),
        linked = listOf(RelativePath(value = PREVIEW_LINKED)),
        isIndexReady = true
    )

    NotekeaPreviewThemes {
        LazyColumn(modifier = Modifier.height(height = PREVIEW_HEIGHT_DP.dp)) {
            relatedItems(
                state = state,
                onIntent = {},
                actions = ConnectionActions(
                    onOpen = {},
                    onReveal = { _, _ -> },
                    onOpenBeside = {},
                    onInsertLink = {}
                ),
                page = { it() }
            )
        }
    }
}

private const val HEADER_ITEM = "related-header"
private const val LINKED_HEADER_ITEM = "linked-header"
private const val LINKED_ITEM = "linked"
private const val LINKED_KEY_PREFIX = "linked:"
private const val PREVIEW_HEIGHT_DP = 200
private const val RELATED_ITEM = "related"
private const val RELATED_PREFIX = "related:"
private const val PREVIEW_NOTE = "Recipes/Tomato soup.md"
private const val PREVIEW_LINKED = "Recipes/Weekly menu.md"
private const val PREVIEW_TEXT = "Summer tomatoes from the beds make it sweeter."
