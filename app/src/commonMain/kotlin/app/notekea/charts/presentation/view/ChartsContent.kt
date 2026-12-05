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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import app.notekea.charts.domain.ChartArrow
import app.notekea.charts.domain.ChartLayout
import app.notekea.charts.presentation.ChartsState
import app.notekea.charts.presentation.chartName
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.charts_empty_message
import app.notekea.resources.charts_empty_title
import app.notekea.resources.charts_new
import app.notekea.resources.charts_title
import app.notekea.resources.charts_unreadable
import org.jetbrains.compose.resources.stringResource

private const val CARD_MIN_DP = 220
private const val PICTURE_DP = 140

/**
 * The Charts tab: every chart of the vault as a card with its picture, its name and folder, each opening its editor
 * ([onOpen]); New chart ([onCreate]) above them, and with none an invitation to make the first.
 */
@Composable
fun ChartsContent(
    state: ChartsState,
    onCreate: () -> Unit,
    onOpen: (RelativePath) -> Unit,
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
            ChartsGrid(state = state, onOpen = onOpen)
        }
    }
}

@Composable
private fun ChartsGrid(state: ChartsState, onOpen: (RelativePath) -> Unit) {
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
                onOpen = { onOpen(path) }
            )
        }
    }
}

@Composable
private fun ChartCard(path: RelativePath, chart: Chart?, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium

    val card = Modifier
        .clip(shape = shape)
        .border(width = NotekeaDimensions.BorderWidth, color = colors.outlineVariant, shape = shape)
        .clickable(role = Role.Button, onClick = onOpen)

    Column(modifier = card) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height = PICTURE_DP.dp)
                .background(color = colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (chart == null) {
                Text(
                    text = stringResource(resource = Res.string.charts_unreadable),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            } else {
                ChartPicture(
                    chart = chart,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(modifier = Modifier.padding(all = NotekeaDimensions.SpacingS)) {
            Text(
                text = path.chartName,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            path
                .parent
                ?.takeUnless { it.isRoot }
                ?.let { folder ->
                    Text(
                        text = folder.value,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
        }
    }
}

private const val CHART_CARD = "chart"

@Preview
@Composable
private fun ChartsContentPreview() {
    val chart = ChartLayout.of(
        steps = listOf("Order", "Paid?", "Send"),
        arrows = listOf(
            ChartArrow(from = "Order", to = "Paid?"),
            ChartArrow(from = "Paid?", to = "Send", label = "yes")
        )
    )

    val path = RelativePath(value = "Shop/Orders.canvas")

    NotekeaPreviewThemes {
        ChartsContent(
            state = ChartsState(
                paths = listOf(path),
                listed = mapOf(path to chart),
                isLoading = false
            ),
            onCreate = {},
            onOpen = {}
        )
    }
}
