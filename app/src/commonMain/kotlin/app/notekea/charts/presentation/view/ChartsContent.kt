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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.Chart
import app.notekea.charts.presentation.ChartsState
import app.notekea.charts.presentation.chartName
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.charts_copy_suffix
import app.notekea.resources.charts_delete
import app.notekea.resources.charts_duplicate
import app.notekea.resources.charts_empty_chart
import app.notekea.resources.charts_empty_message
import app.notekea.resources.charts_empty_title
import app.notekea.resources.charts_new
import app.notekea.resources.charts_open
import app.notekea.resources.charts_options
import app.notekea.resources.charts_rename
import app.notekea.resources.charts_reveal
import app.notekea.resources.charts_title
import app.notekea.resources.charts_unreadable
import app.notekea.resources.charts_used
import app.notekea.resources.charts_used_none
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val CARD_MIN_DP = 220
private const val PICTURE_DP = 140
private const val ICON_DP = 18

/**
 * The Charts tab: every chart of the vault as a card with its picture, its name and where it shows, each opening its
 * editor or acted on from its menu ([actions]); New chart ([onCreate]) above them, or an invitation to the first.
 */
@Composable
fun ChartsContent(
    state: ChartsState,
    onCreate: () -> Unit,
    actions: ChartCardActions,
    modifier: Modifier = Modifier
) {
    val isEmpty = state.paths.isEmpty() && !state.isLoading

    Column(modifier = modifier.fillMaxSize().padding(all = NotekeaDimensions.SpacingL)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(resource = Res.string.charts_title),
                modifier = Modifier.weight(weight = 1f),
                style = MaterialTheme.typography.titleLarge
            )

            if (!isEmpty) {
                NotekeaButton(
                    text = stringResource(resource = Res.string.charts_new),
                    onClick = onCreate
                )
            }
        }

        if (isEmpty) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    title = stringResource(resource = Res.string.charts_empty_title),
                    message = stringResource(resource = Res.string.charts_empty_message),
                    action = {
                        NotekeaButton(
                            text = stringResource(resource = Res.string.charts_new),
                            onClick = onCreate
                        )
                    }
                )
            }
        } else {
            ChartsGrid(state = state, actions = actions)
        }
    }
}

@Composable
private fun ChartsGrid(state: ChartsState, actions: ChartCardActions) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = CARD_MIN_DP.dp),
        modifier = Modifier.padding(top = NotekeaDimensions.SpacingM),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingM),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingM)
    ) {
        items(
            items = state.paths,
            key = { it.value },
            contentType = { CHART_CARD }
        ) { path ->
            ChartCard(
                path = path,
                chart = state.listed[path],
                usedBy = state.usedBy[path].orEmpty().size,
                actions = actions
            )
        }
    }
}

// Every card is as tall as the others: the picture has a fixed height, and the line under the name is always there.
@Composable
private fun ChartCard(path: RelativePath, usedBy: Int, actions: ChartCardActions, chart: Chart?) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium

    val card = Modifier
        .clip(shape = shape)
        .border(width = NotekeaDimensions.BorderWidth, color = colors.outlineVariant, shape = shape)
        .background(color = colors.surface)
        .clickable(role = Role.Button) { actions.onOpen(path) }

    Column(modifier = card) {
        CardPicture(path = path, chart = chart)
        HorizontalDivider(thickness = NotekeaDimensions.BorderWidth, color = colors.outlineVariant)

        Row(
            modifier = Modifier.padding(
                start = NotekeaDimensions.SpacingM,
                end = NotekeaDimensions.SpacingXs,
                top = NotekeaDimensions.SpacingS,
                bottom = NotekeaDimensions.SpacingS
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
        ) {
            Icon(
                imageVector = NotekeaIcons.Chart,
                contentDescription = null,
                modifier = Modifier.size(size = ICON_DP.dp),
                tint = colors.primary
            )

            CardWords(
                path = path,
                usedBy = usedBy,
                modifier = Modifier.weight(weight = 1f)
            )

            CardMenu(path = path, actions = actions)
        }
    }
}

@Composable
private fun CardPicture(path: RelativePath, chart: Chart?) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height = PICTURE_DP.dp)
            .background(color = colors.surfaceContainerLow),
        contentAlignment = Alignment.Center
    ) {
        when {
            chart == null -> {
                Text(
                    text = stringResource(resource = Res.string.charts_unreadable),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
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

                    Text(
                        text = stringResource(resource = Res.string.charts_empty_chart),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            else -> {
                ChartPicture(
                    chart = chart,
                    description = path.chartName,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

// The chart's name, then its folder and the notes that show it, on one line each.
@Composable
private fun CardWords(path: RelativePath, usedBy: Int, modifier: Modifier) {
    val folder = path.parent?.takeUnless { it.isRoot }?.value

    val shown = if (usedBy == 0) {
        stringResource(resource = Res.string.charts_used_none)
    } else {
        pluralStringResource(Res.plurals.charts_used, usedBy, usedBy)
    }

    Column(modifier = modifier) {
        Text(
            text = path.chartName,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = listOfNotNull(folder, shown).joinToString(separator = " · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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

private const val CHART_CARD = "chart"

@Preview
@Composable
private fun ChartsContentPreview() {
    val path = RelativePath(value = "Shop/Orders.canvas")

    NotekeaPreviewThemes {
        ChartsContent(
            state = ChartsState(
                paths = listOf(path),
                listed = mapOf(path to ChartSamples.ORDERS),
                isLoading = false
            ),
            onCreate = {},
            actions = ChartCardActions()
        )
    }
}
