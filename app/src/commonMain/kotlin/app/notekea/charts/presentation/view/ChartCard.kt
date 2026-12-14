package app.notekea.charts.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.Chart
import app.notekea.charts.presentation.chartName
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.charts_boxes
import app.notekea.resources.charts_copy_suffix
import app.notekea.resources.charts_delete
import app.notekea.resources.charts_duplicate
import app.notekea.resources.charts_empty_chart
import app.notekea.resources.charts_open
import app.notekea.resources.charts_options
import app.notekea.resources.charts_rename
import app.notekea.resources.charts_reveal
import app.notekea.resources.charts_unreadable
import app.notekea.resources.charts_used
import app.notekea.resources.charts_used_none
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val PICTURE_DP = 170

/**
 * A chart in the Charts tab: its picture large on a panel of its own, then its name with its
 * menu, how many boxes it has and the notes that show it; a click anywhere opens it.
 */
@Composable
internal fun ChartCard(
    path: RelativePath,
    usedBy: Int,
    actions: ChartCardActions,
    chart: Chart?,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    val used = if (usedBy == 0) {
        stringResource(resource = Res.string.charts_used_none)
    } else {
        pluralStringResource(Res.plurals.charts_used, usedBy, usedBy)
    }

    Column(
        modifier = modifier
            .clip(shape = MaterialTheme.shapes.medium)
            .clickable(role = Role.Button) { actions.onOpen(path) }
            .pointerHoverIcon(icon = PointerIcon.Hand)
    ) {
        CardPicture(path = path, chart = chart)

        Row(
            modifier = Modifier.padding(top = NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = path.chartName,
                modifier = Modifier.weight(weight = 1f),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            CardMenu(path = path, actions = actions)
        }

        chart?.let {
            val boxes = it.nodes.size
            Muted(text = pluralStringResource(Res.plurals.charts_boxes, boxes, boxes))
        }

        Muted(text = used)
    }
}

@Composable
private fun Muted(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun CardPicture(path: RelativePath, chart: Chart?) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height = PICTURE_DP.dp)
            .clip(shape = shape)
            .background(color = colors.surfaceContainerHigh)
            .border(
                width = NotekeaDimensions.BorderWidth,
                color = colors.outlineVariant,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            chart == null -> {
                Muted(text = stringResource(resource = Res.string.charts_unreadable))
            }

            chart.nodes.isEmpty() -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
                ) {
                    Icon(
                        imageVector = NotekeaIcons.Chart,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant
                    )

                    Muted(text = stringResource(resource = Res.string.charts_empty_chart))
                }
            }

            else -> {
                ChartPicture(
                    chart = chart,
                    description = path.chartName,
                    modifier = Modifier.fillMaxSize().padding(all = NotekeaDimensions.SpacingM)
                )
            }
        }
    }
}

// More than its click: the card's own actions, Delete apart at the end.
@Composable
private fun CardMenu(path: RelativePath, actions: ChartCardActions) {
    val copy = stringResource(resource = Res.string.charts_copy_suffix)

    val main = listOf(
        NotekeaMenuItem(
            label = stringResource(resource = Res.string.charts_open),
            onClick = { actions.onOpen(path) },
            icon = NotekeaIcons.Chart
        ),
        NotekeaMenuItem(
            label = stringResource(resource = Res.string.charts_rename),
            onClick = { actions.onRename(path) },
            icon = NotekeaIcons.Rename
        ),
        NotekeaMenuItem(
            label = stringResource(resource = Res.string.charts_duplicate),
            onClick = { actions.onDuplicate(path, copy) },
            icon = NotekeaIcons.Duplicate
        ),
        NotekeaMenuItem(
            label = stringResource(resource = Res.string.charts_reveal),
            onClick = { actions.onReveal(path) },
            icon = NotekeaIcons.Files
        )
    )

    val delete = NotekeaMenuItem(
        label = stringResource(resource = Res.string.charts_delete),
        onClick = { actions.onDelete(path) },
        icon = NotekeaIcons.Delete,
        isDestructive = true
    )

    NotekeaMenuButton(
        icon = NotekeaIcons.More,
        label = stringResource(resource = Res.string.charts_options),
        sections = listOf(main, listOf(delete)),
        takesFocus = false
    )
}

@Preview
@Composable
private fun ChartCardPreview() {
    NotekeaPreviewThemes {
        ChartCard(
            path = RelativePath(value = "charts/Orders.canvas"),
            chart = ChartSamples.ORDERS,
            usedBy = 2,
            actions = ChartCardActions()
        )
    }
}
