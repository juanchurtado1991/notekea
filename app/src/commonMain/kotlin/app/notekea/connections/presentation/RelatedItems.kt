package app.notekea.connections.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
    if (!state.isShown) return

    item(HEADER_ITEM, HEADER_ITEM) {
        page {
            ConnectionsHeader(
                stringResource(Res.string.connections_related),
                state.related.size.takeIf { it > 0 }
            )

            errorText(state.error)?.let { ConnectionsMuted(it) }
        }
    }

    items(
        state.related,
        {
            RELATED_PREFIX + it.path.value
        },
        { RELATED_ITEM }
    ) {
        page { RelatedRow(it, actions) }
    }

    linkedItems(state, onIntent, actions, page)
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
        { actions.onOpen(path) },
        { actions.onOpenBeside(path) }
    ) {
        NotekeaPassageRow(
            path.nameWithoutExtension,
            folderOf(path),
            note.snippet.text,
            note.snippet.keywords,
            looks.iconOf(path.value),
            { actions.onOpen(path) },
            accessibilityActions = listOf(
                connectionAction(beside) { actions.onOpenBeside(path) },
                connectionAction(insertLink) { actions.onInsertLink(path) }
            )
        ) {
            NotekeaIconButton(
                NotekeaIcons.SidePanel,
                beside,
                { actions.onOpenBeside(path) }
            )

            NotekeaIconButton(
                NotekeaIcons.NoteLink,
                insertLink,
                { actions.onInsertLink(path) }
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

    item(LINKED_HEADER_ITEM, LINKED_HEADER_ITEM) {
        page {
            ConnectionsHeader(
                stringResource(Res.string.related_linked),
                isOpen = state.isLinkedOpen,
                onToggle = { onIntent(RelatedNotesIntent.OnLinkedToggle) },
                count = state.linked.size
            )
        }
    }

    if (!state.isLinkedOpen) return

    items(
        state.linked,
        {
            LINKED_KEY_PREFIX + it.value
        },
        { LINKED_ITEM }
    ) { path ->
        page { LinkedRow(path, actions) }
    }
}

@Composable
private fun LinkedRow(path: RelativePath, actions: ConnectionActions) {
    ConnectionMenu(
        { actions.onOpen(path) },
        { actions.onOpenBeside(path) }
    ) {
        Text(
            path.nameWithoutExtension,
            Modifier
                .fillMaxWidth()
                .focusBorder(
                    color = MaterialTheme.colorScheme.primary,
                    shape = MaterialTheme.shapes.small
                ).clickable(role = Role.Button) { actions.onOpen(path) }
                .pointerHoverIcon(icon = PointerIcon.Hand)
                .padding(
                    NotekeaDimensions.SpacingM,
                    NotekeaDimensions.SpacingXs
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
        PREVIEW_TEXT,
        0..PREVIEW_TEXT.lastIndex
    )

    val state = RelatedNotesState(
        related = listOf(
            RelatedNote(RelativePath(PREVIEW_NOTE), 1f, snippet)
        ),
        linked = listOf(RelativePath(PREVIEW_LINKED)),
        isIndexReady = true
    )

    NotekeaPreviewThemes {
        LazyColumn(Modifier.height(PREVIEW_HEIGHT_DP.dp)) {
            relatedItems(
                state,
                {},
                ConnectionActions(
                    {},
                    { _, _ -> },
                    {},
                    {}
                ),
                { it() }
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
