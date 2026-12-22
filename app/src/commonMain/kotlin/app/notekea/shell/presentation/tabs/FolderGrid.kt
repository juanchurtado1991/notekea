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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaGridCard
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.folder_empty_message
import app.notekea.resources.folder_empty_title
import app.notekea.resources.note_panel_folder_notes
import app.notekea.tree.domain.FolderCard
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val CARD_MIN_WIDTH_DP = 168
private const val CARD_MAX_WIDTH_DP = CARD_MIN_WIDTH_DP * 2
private const val CARD_RATIO = 4f / 3f
private const val PREVIEW_HEIGHT_DP = 420
private const val PREVIEW_WIDTH_DP = 720

/**
 * A folder shown in a tab: its name, how many files it holds in all ([fileCount]) and a grid of [cards] for what is
 * directly inside it. A note's card shows the first picture it embeds and an image's card the image ([covers], asked
 * for with [onCoverNeeded] as cards come into view). [cardMenu] wraps each card with its menu.
 */
@Composable
fun FolderGrid(
    folder: RelativePath,
    fileCount: Int,
    cards: List<FolderCard>,
    covers: Map<RelativePath, ImageBitmap?>,
    onOpen: (RelativePath) -> Unit,
    onCoverNeeded: (RelativePath, IntSize) -> Unit,
    cardMenu: @Composable (FolderCard, @Composable () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.padding(NotekeaDimensions.SpacingXl)) {
            Text(folder.name, style = MaterialTheme.typography.headlineSmall)

            Text(
                pluralStringResource(
                    Res.plurals.note_panel_folder_notes,
                    fileCount,
                    fileCount
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    onCoverNeeded,
                    cardMenu
                )
            }
        }
    }
}

@Composable
private fun Cards(
    cards: List<FolderCard>,
    covers: Map<RelativePath, ImageBitmap?>,
    onOpen: (RelativePath) -> Unit,
    onCoverNeeded: (RelativePath, IntSize) -> Unit,
    cardMenu: @Composable (FolderCard, @Composable () -> Unit) -> Unit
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
            val hasCover = card.kind == FolderCard.Kind.NOTE || card.kind == FolderCard.Kind.IMAGE

            if (hasCover) {
                LaunchedEffect(card.path) { onCoverNeeded(card.path, coverSize) }
            }

            val isNote = card.kind == FolderCard.Kind.NOTE

            cardMenu(card) {
                NotekeaGridCard(
                    if (isNote) card.path.nameWithoutExtension else card.path.name,
                    iconOf(card.kind),
                    { onOpen(card.path) },
                    image = covers[card.path]
                )
            }
        }
    }
}

private fun iconOf(kind: FolderCard.Kind): ImageVector = when (kind) {
    FolderCard.Kind.FOLDER -> NotekeaIcons.Folder
    FolderCard.Kind.NOTE -> NotekeaIcons.Note
    FolderCard.Kind.IMAGE -> NotekeaIcons.ImageFile
    FolderCard.Kind.FILE -> NotekeaIcons.OtherFile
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
                listOf("Recipes/Breakfast", "Recipes/Arepas.md", "Recipes/Menu.pdf").map {
                    val kind = when {
                        it.endsWith(".md") -> FolderCard.Kind.NOTE
                        it.endsWith(".pdf") -> FolderCard.Kind.FILE
                        else -> FolderCard.Kind.FOLDER
                    }

                    FolderCard(RelativePath(it), kind)
                },
                emptyMap(),
                {},
                { _, _ -> },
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
                { _, card -> card() }
            )
        }
    }
}
