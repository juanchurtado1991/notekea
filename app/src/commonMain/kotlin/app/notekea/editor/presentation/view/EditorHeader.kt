package app.notekea.editor.presentation.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DayNeighbors
import app.notekea.core.notes.presentation.notesErrorMessage
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaCardTooltip
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaTooltip
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTitleField
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.LocalGraphOpener
import app.notekea.core.presentation.platform.label
import app.notekea.core.presentation.readableDate
import app.notekea.editor.presentation.model.EditorHeaderData
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.model.PropertyChoices
import app.notekea.editor.presentation.noteinfo.NoteInfo
import app.notekea.editor.presentation.noteinfo.NoteInfoRows
import app.notekea.editor.presentation.properties.PropertiesView
import app.notekea.editor.presentation.toolbar.EditorToolbar
import app.notekea.editor.presentation.toolbar.ToolbarFormat
import app.notekea.resources.Res
import app.notekea.resources.editor_bookmark_add
import app.notekea.resources.editor_bookmark_remove
import app.notekea.resources.editor_meta_edited
import app.notekea.resources.editor_meta_reading
import app.notekea.resources.editor_meta_tasks
import app.notekea.resources.editor_next_day
import app.notekea.resources.editor_previous_day
import app.notekea.resources.editor_reveal_folder
import app.notekea.resources.editor_title_label
import app.notekea.resources.graph_open_note
import app.notekea.resources.status_words
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val INFO_CARD_WIDTH_DP = 260
private const val META_SEPARATOR = " · "
private const val PATH_SEPARATOR = " / "

/**
 * The note's [folder] at the start of the toolbar's line, muted, turning to the link color under the pointer: a click
 * shows it in Files.
 */
@Composable
internal fun FolderPath(folder: RelativePath, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }

    val isHovered by interaction.collectIsHoveredAsState()

    val colors = MaterialTheme.colorScheme
    val color = if (isHovered) colors.primary else colors.onSurfaceVariant

    NotekeaTooltip(label = stringResource(resource = Res.string.editor_reveal_folder)) {
        Row(
            modifier = Modifier
                .clip(shape = MaterialTheme.shapes.small)
                .hoverable(interactionSource = interaction)
                .pointerHoverIcon(icon = PointerIcon.Hand)
                .focusProperties { canFocus = false }
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                ),
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = NotekeaIcons.Folder,
                contentDescription = null,
                modifier = Modifier.size(size = NotekeaDimensions.BadgeIconSize),
                tint = color
            )

            Text(
                text = folder
                    .value
                    .split(RelativePath.SEPARATOR)
                    .joinToString(separator = PATH_SEPARATOR),
                style = MaterialTheme.typography.bodySmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** The note's header: its title (editable: it renames the note), its star and a daily note's arrows, its properties. */
@Composable
internal fun EditorHeader(
    state: EditorState,
    header: EditorHeaderData,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
) {
    val path = state.notePath ?: return

    Row(verticalAlignment = Alignment.CenterVertically) {
        NotekeaTitleField(
            value = path.nameWithoutExtension,
            onCommit = { onIntent(EditorIntent.OnTitleCommit(name = it)) },
            label = stringResource(resource = Res.string.editor_title_label),
            modifier = Modifier.weight(weight = 1f),
            isError = state.titleError != null,
            onEdit = {
                if (state.titleError != null) onIntent(EditorIntent.OnTitleErrorDismiss)
            }
        )

        GraphButton(note = path)

        BookmarkStar(
            isBookmarked = header.isBookmarked,
            platformConventions = platformConventions,
            onIntent = onIntent
        )

        header.dayNeighbors?.let {
            DayArrows(
                neighbors = it,
                platformConventions = platformConventions,
                onIntent = onIntent
            )
        }
    }

    NoteMetaLine(info = state.info)

    state.titleError?.let { error ->
        Text(
            text = notesErrorMessage(error = error, platformConventions = platformConventions),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }

    PropertiesView(
        state = state,
        onIntent = onIntent,
        modifier = Modifier.padding(top = NotekeaDimensions.SpacingL)
    )
}

/**
 * Under the title, one muted line: when the note was last edited, its words, reading time and, when it has tasks, how
 * many are done; hovering it shows all of Note info. Nothing until it knows.
 */
@Composable
private fun NoteMetaLine(info: NoteInfo) {
    val stats = info.stats

    val parts = listOfNotNull(
        info.modifiedAt?.let {
            stringResource(Res.string.editor_meta_edited, readableDate(date = it.date))
        },
        stats?.let { pluralStringResource(Res.plurals.status_words, it.words, it.words) },
        stats?.let { stringResource(Res.string.editor_meta_reading, it.readingMinutes) },
        stats?.takeIf { it.tasks > 0 }?.let {
            pluralStringResource(Res.plurals.editor_meta_tasks, it.tasks, it.doneTasks, it.tasks)
        }
    )

    if (parts.isEmpty()) return

    NotekeaCardTooltip(
        card = {
            Box(modifier = Modifier.width(width = INFO_CARD_WIDTH_DP.dp)) {
                NoteInfoRows(info = info)
            }
        }
    ) {
        Text(
            text = parts.joinToString(separator = META_SEPARATOR),
            modifier = Modifier.padding(top = NotekeaDimensions.SpacingS),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Beside the star: the graph's tab opened around the note, where the window offers it ([LocalGraphOpener]). */
@Composable
private fun GraphButton(note: RelativePath) {
    val openGraph = LocalGraphOpener.current ?: return

    NotekeaIconButton(
        icon = NotekeaIcons.Graph,
        label = stringResource(resource = Res.string.graph_open_note),
        onClick = { openGraph(note) },
        takesFocus = false
    )
}

/** The star beside the title: filled in yellow while the note is bookmarked. */
@Composable
private fun BookmarkStar(
    isBookmarked: Boolean,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
) {
    val strings = Res.string
    val label = if (isBookmarked) strings.editor_bookmark_remove else strings.editor_bookmark_add

    NotekeaIconButton(
        icon = if (isBookmarked) NotekeaIcons.Bookmarked else NotekeaIcons.Bookmark,
        label = stringResource(resource = label),
        onClick = { onIntent(EditorIntent.OnBookmarkToggle) },
        shortcutHint = platformConventions.bookmarkShortcut.label(
            operatingSystem = platformConventions.operatingSystem
        ),
        takesFocus = false,
        tint = if (isBookmarked) NotekeaColors.bookmark else null
    )
}

/** A daily note's arrows to the daily notes before and after it, each greyed out when there is none on its side. */
@Composable
private fun DayArrows(
    neighbors: DayNeighbors,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
) {
    val operatingSystem = platformConventions.operatingSystem

    NotekeaIconButton(
        icon = NotekeaIcons.PreviousDay,
        label = stringResource(resource = Res.string.editor_previous_day),
        onClick = { onIntent(EditorIntent.OnDayStep(step = -1)) },
        enabled = neighbors.previous != null,
        shortcutHint = platformConventions.previousDayShortcut.label(
            operatingSystem = operatingSystem
        ),
        takesFocus = false
    )

    NotekeaIconButton(
        icon = NotekeaIcons.NextDay,
        label = stringResource(resource = Res.string.editor_next_day),
        onClick = { onIntent(EditorIntent.OnDayStep(step = 1)) },
        enabled = neighbors.next != null,
        shortcutHint = platformConventions.nextDayShortcut.label(operatingSystem = operatingSystem),
        takesFocus = false
    )
}

/** The formatting toolbar, beside the note's folder ([active]: the formats at the cursor); none without a note. */
@Composable
internal fun NoteToolbar(
    isSource: Boolean,
    active: Set<ToolbarFormat>,
    propertyChoices: PropertyChoices,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit,
    path: RelativePath?,
    modifier: Modifier = Modifier
) {
    if (path == null) return

    EditorToolbar(
        isSource = isSource,
        active = active,
        propertyChoices = propertyChoices,
        platformConventions = platformConventions,
        onIntent = onIntent,
        modifier = modifier,
        leading = {
            path
                .parent
                ?.takeUnless { it.isRoot }
                ?.let { folder ->
                    FolderPath(
                        folder = folder,
                        onClick = { onIntent(EditorIntent.OnFolderReveal) }
                    )
                }
        }
    )
}

@Preview
@Composable
private fun EditorHeaderPreview() {
    NotekeaPreviewThemes {
        Column {
            EditorHeader(
                state = EditorPreviewData.state(),
                header = EditorHeaderData(dayNeighbors = null, isBookmarked = true),
                platformConventions = EditorPreviewData.platformConventions,
                onIntent = {}
            )
        }
    }
}

@Preview
@Composable
private fun FolderPathPreview() {
    NotekeaPreviewThemes {
        FolderPath(folder = RelativePath(value = "Recipes/Venezuelan"), onClick = {})
    }
}

@Preview
@Composable
private fun NoteToolbarPreview() {
    val state = EditorPreviewData.state()

    NotekeaPreviewThemes {
        NoteToolbar(
            isSource = false,
            active = setOf(ToolbarFormat.BOLD),
            propertyChoices = state.propertyChoices,
            platformConventions = EditorPreviewData.platformConventions,
            onIntent = {},
            path = state.notePath
        )
    }
}
