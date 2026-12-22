package app.notekea.tree.presentation.view

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.NotekeaSectionHeader
import app.notekea.core.presentation.designsystem.components.NotekeaTreeItem
import app.notekea.core.presentation.designsystem.components.layout.NotekeaFold
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.missingEntry
import app.notekea.resources.Res
import app.notekea.resources.tree_bookmark_missing_remove
import app.notekea.resources.tree_bookmark_remove
import app.notekea.resources.tree_bookmarks
import app.notekea.tree.presentation.filepreview.fileIconOf
import app.notekea.tree.presentation.filepreview.fileTintOf
import app.notekea.tree.presentation.model.BookmarkIntent
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val PREVIEW_WIDTH_DP = 300

/**
 * The vault's bookmarks above the tree, under a header that folds them; nothing while there are none. A bookmark opens
 * its entry in a tab and selects it in the tree; dragged up or down, it moves among the others; its menu removes it.
 * One whose entry is no longer in the vault is struck through, with a ✕ that removes it.
 */
@Composable
internal fun BookmarksSection(
    state: VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val paths = state.bookmarks.paths
    if (paths.isEmpty()) return

    Column(modifier.fillMaxWidth().padding(horizontal = NotekeaDimensions.SpacingXs)) {
        NotekeaSectionHeader(
            stringResource(Res.string.tree_bookmarks),
            isOpen = state.isBookmarksExpanded,
            onToggle = { onIntent(BookmarkIntent.OnSectionToggle) },
            count = paths.size
        )

        NotekeaFold(state.isBookmarksExpanded) {
            paths.forEachIndexed { index, path ->
                BookmarkRow(
                    path,
                    index,
                    paths.size,
                    state,
                    onIntent
                )
            }
        }
    }
}

/** One bookmark, draggable along the list, with its menu. */
@Composable
private fun BookmarkRow(
    path: RelativePath,
    index: Int,
    count: Int,
    state: VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit
) {
    val isMissing = !state.isLoading && path !in state.tree

    val menu = listOf(
        listOf(
            NotekeaMenuItem(
                stringResource(Res.string.tree_bookmark_remove),
                { onIntent(BookmarkIntent.OnRemove(path)) },
                NotekeaIcons.Bookmark
            )
        )
    )

    NotekeaContextMenuArea(
        menu,
        Modifier.bookmarkDrag(
            index,
            count,
            { from, to ->
                onIntent(
                    BookmarkIntent.OnMove(from, to)
                )
            }
        )
    ) {
        val labelContent: (@Composable () -> Unit)? = if (isMissing) {
            { MissingLabel(path, onIntent) }
        } else {
            null
        }

        NotekeaTreeItem(
            labelOf(path),
            1,
            { onIntent(BookmarkIntent.OnClick(path)) },
            iconOf(path, state),
            iconTint = fileTintOf(path = path).takeUnless {
                path in state.tree.folders
            },
            selected = path == state.selectedPath,
            takesFocus = true,
            labelContent = labelContent
        )
    }
}

/**
 * A bookmark row follows the pointer up and down while dragged, above the others, and once let go moves to the place
 * it reached among the [count] bookmarks ([onMove] from its [index]), a row height at a time.
 */
@Composable
private fun Modifier.bookmarkDrag(
    index: Int,
    count: Int,
    onMove: (from: Int, to: Int) -> Unit
): Modifier {
    var dragged by remember { mutableFloatStateOf(0f) }

    val rowHeight = with(LocalDensity.current) { NotekeaDimensions.TreeRowHeight.toPx() }

    val currentIndex by rememberUpdatedState(index)
    val currentCount by rememberUpdatedState(count)
    val currentOnMove by rememberUpdatedState(onMove)

    return zIndex(zIndex = if (dragged == 0f) 0f else 1f)
        .graphicsLayer { translationY = dragged }
        .pointerInput(Unit) {
            fun drop() {
                val target = (currentIndex + (dragged / rowHeight).roundToInt()).coerceIn(
                    0,
                    currentCount - 1
                )

                dragged = 0f
                if (target != currentIndex) currentOnMove(currentIndex, target)
            }

            detectDragGestures(
                onDragEnd = { drop() },
                onDragCancel = { dragged = 0f }
            ) { change, amount ->
                change.consume()
                dragged += amount.y
            }
        }
}

/**
 * A bookmark whose entry is gone: its name muted and struck through, and a ✕ that removes it, its tooltip saying why.
 */
@Composable
private fun MissingLabel(path: RelativePath, onIntent: (VaultTreeIntent) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            labelOf(path),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.missingEntry,
            textDecoration = TextDecoration.LineThrough,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        NotekeaIconButton(
            NotekeaIcons.Close,
            stringResource(Res.string.tree_bookmark_missing_remove),
            { onIntent(BookmarkIntent.OnRemove(path)) },
            takesFocus = false
        )
    }
}

/** A note by its name without `.md`, a folder or another file by its name. */
private fun labelOf(path: RelativePath): String = if (path.isMarkdown) path.nameWithoutExtension else path.name

/** The icon of what the bookmark points to: a folder, a note, or another file by its kind. */
private fun iconOf(path: RelativePath, state: VaultTreeState): ImageVector = when {
    path in state.tree.folders -> NotekeaIcons.Folder
    path.isMarkdown -> NotekeaIcons.Note
    else -> fileIconOf(path)
}

@Preview
@Composable
private fun BookmarksSectionPreview() {
    NotekeaPreviewThemes {
        BookmarksSection(
            TreePreviewData.state().let { state ->
                state.copy(
                    bookmarks = state
                        .bookmarks
                        .toggled(
                            path = state.rows.first().path
                        ).toggled(RelativePath(PREVIEW_MISSING))
                )
            },
            {},
            Modifier.width(PREVIEW_WIDTH_DP.dp)
        )
    }
}

private const val PREVIEW_MISSING = "Old plan.md"
