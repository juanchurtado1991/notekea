package app.notekea.editor.presentation.toolbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.label
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.model.PropertyChoices
import app.notekea.resources.Res
import app.notekea.resources.editor_find
import app.notekea.resources.editor_source
import app.notekea.resources.format_bold
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val LEADING_MAX_WIDTH_DP = 220
private const val PREVIEW_WIDTH_DP = 760

/**
 * The toolbar, at the end of the note's top line after [leading] (its folder): the formatting groups, marked while the
 * cursor is in their format ([active]), then [outline] when it is a button, Source and Find; what does not fit
 * moves into More ([ToolbarFit]).
 */
@Composable
fun EditorToolbar(
    isSource: Boolean,
    active: Set<ToolbarFormat>,
    propertyChoices: PropertyChoices,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier = Modifier,
    outline: (@Composable () -> Unit)? = null,
    leading: @Composable () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(color = MaterialTheme.colorScheme.surface)
            .padding(vertical = NotekeaDimensions.SpacingXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.widthIn(max = LEADING_MAX_WIDTH_DP.dp)) { leading() }

        BoxWithConstraints(modifier = Modifier.weight(weight = 1f)) {
            // The outline's button, when the pane is too narrow for the margin, takes room from the groups.
            val outlineRoom = if (outline != null) NotekeaDimensions.CompactControlSize else 0.dp
            val fit = ToolbarFit.of(width = maxWidth - outlineRoom)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FormattingGroups(
                    fit = fit,
                    active = active,
                    propertyChoices = propertyChoices,
                    platformConventions = platformConventions,
                    onIntent = onIntent
                )

                Spacer(modifier = Modifier.width(width = NotekeaDimensions.SpacingS))

                outline?.invoke()

                EndButtons(
                    isSource = isSource,
                    platformConventions = platformConventions,
                    onIntent = onIntent
                )
            }
        }
    }
}

/**
 * Source, marked while the note is shown as written ([isSource]), and Find in note, at the end; the side panel is
 * shown or hidden from the tool rail.
 */
@Composable
private fun EndButtons(
    isSource: Boolean,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
) {
    val operatingSystem = platformConventions.operatingSystem

    ToolbarButton(
        icon = NotekeaIcons.Source,
        label = Res.string.editor_source,
        onClick = { onIntent(EditorIntent.OnSourceModeToggle) },
        shortcutHint = platformConventions
            .toggleSourceShortcut
            .label(operatingSystem = operatingSystem),
        isMarked = isSource
    )

    ToolbarButton(
        icon = NotekeaIcons.Find,
        label = Res.string.editor_find,
        onClick = { onIntent(EditorIntent.OnFindOpen) },
        shortcutHint = platformConventions.findShortcut.label(operatingSystem = operatingSystem)
    )
}

@Composable
internal fun ToolbarButton(
    icon: ImageVector,
    label: StringResource,
    onClick: () -> Unit,
    shortcutHint: String? = null,
    isMarked: Boolean = false
) {
    NotekeaIconButton(
        icon = icon,
        label = stringResource(resource = label),
        onClick = onClick,
        shortcutHint = shortcutHint,
        takesFocus = false,
        isMarked = isMarked,
        isColoredOnHover = true
    )
}

@Preview
@Composable
private fun EditorToolbarPreview() {
    NotekeaPreviewThemes {
        Column(modifier = Modifier.width(width = PREVIEW_WIDTH_DP.dp)) {
            EditorToolbar(
                isSource = true,
                active = setOf(ToolbarFormat.BOLD, ToolbarFormat.CHECKLIST),
                propertyChoices = PropertyChoices(),
                platformConventions = EditorPreviewData.platformConventions,
                onIntent = {}
            )

            EditorToolbar(
                isSource = false,
                active = emptySet(),
                propertyChoices = PropertyChoices(),
                platformConventions = EditorPreviewData.platformConventions,
                onIntent = {}
            )
        }
    }
}

@Preview
@Composable
private fun ToolbarButtonPreview() {
    NotekeaPreviewThemes {
        ToolbarButton(
            icon = NotekeaIcons.Bold,
            label = Res.string.format_bold,
            onClick = {
            },
            shortcutHint = PREVIEW_HINT
        )
    }
}

private const val PREVIEW_HINT = "Ctrl+B"
