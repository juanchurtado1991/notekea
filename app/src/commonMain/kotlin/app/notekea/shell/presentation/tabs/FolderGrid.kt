package app.notekea.shell.presentation.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaGridCard
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.folder_empty_message
import app.notekea.resources.folder_empty_title
import app.notekea.resources.note_panel_folder_notes
import app.notekea.tree.domain.TreeRow
import app.notekea.tree.presentation.filepreview.fileIconOf
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val CARD_MIN_WIDTH_DP = 168
private const val CARD_MAX_WIDTH_DP = CARD_MIN_WIDTH_DP * 2
private const val CARD_RATIO = 4f / 3f
private const val PREVIEW_HEIGHT_DP = 420
private const val PREVIEW_WIDTH_DP = 720

/**
 * A folder in a tab: its name, its total [fileCount] and a grid of [cards] for its direct children. Note and image
 * cards show [covers], told of with [onCardShown] and [onCardHidden] as they come into view and leave it. [cardMenu]
 * wraps each card with its menu.
 */
@Composable
fun FolderGrid(
    folder: RelativePath,
    fileCount: Int,
    cards: List<TreeRow>,
    covers: Map<RelativePath, ImageBitmap?>,
    onOpen: (RelativePath) -> Unit,
    onCardShown: (RelativePath, IntSize) -> Unit,
    onCardHidden: (RelativePath) -> Unit,
    cardMenu: @Composable (TreeRow, @Composable () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.padding(NotekeaDimensions.SpacingXl)) {
            Text(folder.name, style = MaterialTheme.typography.headlineSmall)

            NotekeaMutedText(
                pluralStringResource(
                    Res.plurals.note_panel_folder_notes,
                    fileCount,
                    fileCount
                ),
                style = MaterialTheme.typography.bodyMedium
            )

            if (cards.isEmpty()) {
                Box(
                    Modifier.fillMaxSize(),
                    Alignment.TopCenter
                ) {
                    EmptyState(
                        stringResource(Res.string.folder_empty_title),
                        stringResource(Res.string.folder_empty_message)
                    )
                }
            } else {
                Cards(
                    cards,
                    covers,
                    onOpen,
                    onCardShown,
                    onCardHidden,
                    cardMenu
                )
            }
        }
    }
}

@Composable
private fun Cards(
    cards: List<TreeRow>,
    covers: Map<RelativePath, ImageBitmap?>,
    onOpen: (RelativePath) -> Unit,
    onCardShown: (RelativePath, IntSize) -> Unit,
    onCardHidden: (RelativePath) -> Unit,
    cardMenu: @Composable (TreeRow, @Composable () -> Unit) -> Unit
) {
    // The largest a card is drawn, in pixels: below twice the narrowest card, or the grid would fit another column.
    val coverSize = with(LocalDensity.current) {
        IntSize(
            CARD_MAX_WIDTH_DP.dp.roundToPx(),
            (CARD_MAX_WIDTH_DP / CARD_RATIO).dp.roundToPx()
        )
    }

    LazyVerticalGrid(
        GridCells.Adaptive(CARD_MIN_WIDTH_DP.dp),
        contentPadding = PaddingValues(top = NotekeaDimensions.SpacingL),
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingM),
        verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingM)
    ) {
        items(
            cards,
            { it.path.value }
        ) { card ->
            val hasCover = when (card) {
                is TreeRow.Folder -> false
                is TreeRow.Note -> true
                is TreeRow.File -> AttachmentKind.of(card.path.name) == AttachmentKind.IMAGE
            }

            if (hasCover) {
                DisposableEffect(card.path, coverSize) {
                    onCardShown(card.path, coverSize)
                    onDispose { onCardHidden(card.path) }
                }
            }

            cardMenu(card) {
                NotekeaGridCard(
                    card.shownName,
                    iconOf(card),
                    { onOpen(card.path) },
                    image = covers[card.path]
                )
            }
        }
    }
}

private fun iconOf(card: TreeRow): ImageVector = when (card) {
    is TreeRow.Folder -> NotekeaIcons.Folder
    is TreeRow.Note -> NotekeaIcons.Note
    is TreeRow.File -> fileIconOf(card.path)
}

@Preview
@Composable
private fun FolderGridPreview() {
    NotekeaPreviewThemes {
        Box(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) {
            FolderGrid(
                RelativePath("Recipes"),
                3,
                listOf(
                    TreeRow.Folder(RelativePath("Recipes/Breakfast"), 0, 1, false),
                    TreeRow.Note(RelativePath("Recipes/Arepas.md"), 0, null),
                    TreeRow.File(RelativePath("Recipes/Menu.pdf"), 0, null)
                ),
                emptyMap(),
                {},
                { _, _ -> },
                {},
                { _, card -> card() }
            )
        }
    }
}

@Preview
@Composable
private fun FolderGridEmptyPreview() {
    NotekeaPreviewThemes {
        Box(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) {
            FolderGrid(
                RelativePath("Empty"),
                0,
                emptyList(),
                emptyMap(),
                {},
                { _, _ -> },
                {},
                { _, card -> card() }
            )
        }
    }
}
