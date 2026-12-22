package app.notekea.cards.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.cards.domain.FolderDeck
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.study_deck_all
import app.notekea.resources.study_deck_root
import org.jetbrains.compose.resources.stringResource

private const val FULL_ROUND = 50
private const val COUNT_ALPHA = 0.2f

/**
 * The decks to study, one chip per top-level folder with cards and one for all of them ([allDue] due), each with
 * how many are due today; [chosen] is the deck studied, all of them when null.
 */
@Composable
internal fun StudyDeckChips(
    decks: List<FolderDeck>,
    allDue: Int,
    onChoose: (RelativePath?) -> Unit,
    chosen: RelativePath?,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier,
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        DeckChip(
            stringResource(Res.string.study_deck_all),
            allDue,
            false,
            chosen == null,
            { onChoose(null) }
        )

        val root = stringResource(Res.string.study_deck_root)

        decks.forEach { deck ->
            val label = deck.folder.name.ifEmpty { root }

            DeckChip(
                label,
                deck.due,
                true,
                deck.folder == chosen,
                { onChoose(deck.folder) }
            )
        }
    }
}

@Composable
private fun DeckChip(
    label: String,
    due: Int,
    isFolder: Boolean,
    isChosen: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(FULL_ROUND)
    val content = if (isChosen) colors.onPrimary else colors.onSurface
    val fill = if (isChosen) colors.primary else colors.surface
    val edge = if (isChosen) colors.primary else colors.outlineVariant
    val icon = if (isChosen) colors.onPrimary else colors.primary

    val countFill = if (isChosen) {
        colors.onPrimary.copy(COUNT_ALPHA)
    } else {
        colors.surfaceVariant
    }

    val count = if (isChosen) colors.onPrimary else colors.onSurfaceVariant

    Row(
        Modifier
            .clip(shape = shape)
            .background(color = fill, shape = shape)
            .border(width = NotekeaDimensions.BorderWidth, color = edge, shape = shape)
            .semantics { selected = isChosen }
            // Never the focus: the Study tab keeps it, for 1 to 4, Space and Enter.
            .focusProperties { canFocus = false }
            .clickable(role = Role.Tab, onClick = onClick)
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .padding(
                NotekeaDimensions.SpacingM,
                NotekeaDimensions.SpacingXs
            ),
        Arrangement.spacedBy(NotekeaDimensions.SpacingXs),
        Alignment.CenterVertically
    ) {
        if (isFolder) {
            Icon(
                NotekeaIcons.Folder,
                null,
                Modifier.size(NotekeaDimensions.IconSize),
                icon
            )
        }

        Text(label, style = MaterialTheme.typography.labelLarge, color = content)

        Text(
            due.toString(),
            Modifier
                .background(color = countFill, shape = CircleShape)
                .padding(horizontal = NotekeaDimensions.SpacingXs),
            style = MaterialTheme.typography.labelSmall,
            color = count
        )
    }
}

@Preview
@Composable
private fun StudyDeckChipsPreview() {
    NotekeaPreviewThemes {
        StudyDeckChips(
            listOf(
                FolderDeck(RelativePath("kmp"), 12),
                FolderDeck(RelativePath("contracts"), 8)
            ),
            20,
            {},
            RelativePath("kmp")
        )
    }
}
