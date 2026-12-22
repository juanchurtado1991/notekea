package app.notekea.charts.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.charts.presentation.ChartsState
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.charts_count
import app.notekea.resources.charts_empty_message
import app.notekea.resources.charts_empty_title
import app.notekea.resources.charts_find
import app.notekea.resources.charts_found_none
import app.notekea.resources.charts_new
import app.notekea.resources.charts_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val CARD_MIN_DP = 240
private const val FIND_WIDTH_DP = 200
private const val CHART_CARD = "chart"

/**
 * The Charts tab: its title and how many charts there are, Find ([onFind]) and New chart
 * ([onCreate]), then every chart found as a card ([ChartCard]) acted on by [actions]; an invitation to the first.
 */
@Composable
fun ChartsContent(
    state: ChartsState,
    onCreate: () -> Unit,
    onFind: (String) -> Unit,
    actions: ChartCardActions,
    modifier: Modifier = Modifier
) {
    val isEmpty = state.paths.isEmpty() && !state.isLoading

    Column(
        modifier.fillMaxSize().padding(NotekeaDimensions.SpacingXl),
        Arrangement.spacedBy(NotekeaDimensions.SpacingL)
    ) {
        if (isEmpty) {
            Box(
                Modifier.fillMaxSize(),
                Alignment.Center
            ) {
                EmptyState(
                    stringResource(Res.string.charts_empty_title),
                    stringResource(Res.string.charts_empty_message),
                    action = {
                        NotekeaButton(
                            stringResource(Res.string.charts_new),
                            onCreate
                        )
                    }
                )
            }
        } else {
            Header(
                state.paths.size,
                state.find,
                onFind,
                onCreate
            )

            ChartsGrid(state, actions)
        }
    }
}

@Composable
private fun Header(count: Int, find: String, onFind: (String) -> Unit, onCreate: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        Arrangement.spacedBy(NotekeaDimensions.SpacingM),
        Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.charts_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                pluralStringResource(Res.plurals.charts_count, count, count),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        NotekeaTextField(
            find,
            onFind,
            Modifier.width(FIND_WIDTH_DP.dp),
            stringResource(Res.string.charts_find)
        )

        NotekeaButton(stringResource(Res.string.charts_new), onCreate)
    }
}

@Composable
private fun ChartsGrid(state: ChartsState, actions: ChartCardActions) {
    val found = state.found
    val isNoneFound = found.isEmpty() && state.find.isNotBlank()

    if (isNoneFound) {
        Text(
            stringResource(resource = Res.string.charts_found_none, state.find.trim()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        return
    }

    LazyVerticalGrid(
        GridCells.Adaptive(CARD_MIN_DP.dp),
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingL),
        verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXl)
    ) {
        items(
            found,
            { it.value },
            contentType = { CHART_CARD }
        ) { path ->
            ChartCard(
                path,
                chart = state.listed[path],
                usedBy = state.usedBy[path].orEmpty().size,
                actions = actions
            )
        }
    }
}

@Preview
@Composable
private fun ChartsContentPreview() {
    val path = RelativePath("charts/Orders.canvas")

    NotekeaPreviewThemes {
        ChartsContent(
            ChartsState(
                listOf(path),
                mapOf(path to ChartSamples.ORDERS),
                isLoading = false
            ),
            {},
            {},
            ChartCardActions()
        )
    }
}
