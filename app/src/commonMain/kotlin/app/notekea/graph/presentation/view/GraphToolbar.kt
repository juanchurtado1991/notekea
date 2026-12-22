package app.notekea.graph.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaCountTabs
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.label
import app.notekea.graph.presentation.model.GraphIntent
import app.notekea.graph.presentation.model.GraphPreviewData
import app.notekea.graph.presentation.model.GraphScope
import app.notekea.graph.presentation.model.GraphState
import app.notekea.resources.Res
import app.notekea.resources.graph_depth_one
import app.notekea.resources.graph_depth_two
import app.notekea.resources.graph_details
import app.notekea.resources.graph_details_key
import app.notekea.resources.graph_find
import app.notekea.resources.graph_orphans
import app.notekea.resources.graph_related
import app.notekea.resources.graph_this_note
import app.notekea.resources.graph_whole_vault
import org.jetbrains.compose.resources.stringResource

private const val SCOPE_WIDTH_DP = 200
private const val DEPTH_WIDTH_DP = 72
private const val MAX_DEPTH = 2

/** Around a note or the whole vault, how deep, what else shows, the selected note's card, and search. */
@Composable
internal fun GraphToolbar(
    state: GraphState,
    platformConventions: PlatformConventions,
    onIntent: (GraphIntent) -> Unit
) {
    val isAround = state.scope == GraphScope.THIS_NOTE

    Row(
        Modifier.fillMaxWidth().padding(NotekeaDimensions.SpacingS),
        Arrangement.spacedBy(NotekeaDimensions.SpacingM),
        Alignment.CenterVertically
    ) {
        ScopeTabs(state, onIntent)

        if (isAround) {
            DepthTabs(state, onIntent)
        }

        Toggle(
            stringResource(
                if (isAround) Res.string.graph_related else Res.string.graph_orphans
            ),
            if (isAround) state.showsRelated else state.showsOrphans,
            {
                onIntent(if (isAround) GraphIntent.OnRelatedToggle else GraphIntent.OnOrphansToggle)
            }
        )

        Spacer(Modifier.weight(1f))

        NotekeaIconButton(
            NotekeaIcons.Inspector,
            stringResource(Res.string.graph_details),
            { onIntent(GraphIntent.OnInspectorToggle) },
            shortcutHint = stringResource(Res.string.graph_details_key),
            isMarked = state.isInspectorOpen
        )

        NotekeaIconButton(
            NotekeaIcons.Find,
            stringResource(Res.string.graph_find),
            { onIntent(GraphIntent.OnSearchOpen) },
            shortcutHint = platformConventions.findShortcut.label(
                platformConventions.operatingSystem
            )
        )
    }
}

@Composable
private fun ScopeTabs(state: GraphState, onIntent: (GraphIntent) -> Unit) {
    NotekeaCountTabs(
        listOf(
            stringResource(Res.string.graph_this_note),
            stringResource(Res.string.graph_whole_vault)
        ),
        listOf(null, null),
        state.scope.ordinal,
        { onIntent(GraphIntent.OnScopeSelect(GraphScope.entries[it])) },
        Modifier.width(SCOPE_WIDTH_DP.dp)
    )
}

@Composable
private fun DepthTabs(state: GraphState, onIntent: (GraphIntent) -> Unit) {
    NotekeaCountTabs(
        listOf(
            stringResource(Res.string.graph_depth_one),
            stringResource(Res.string.graph_depth_two)
        ),
        listOf(null, null),
        (state.depth - 1).coerceIn(
            0,
            MAX_DEPTH - 1
        ),
        { onIntent(GraphIntent.OnDepthSelect(it + 1)) },
        Modifier.width(DEPTH_WIDTH_DP.dp)
    )
}

@Composable
private fun Toggle(label: String, isChecked: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
    ) {
        NotekeaCheckbox(isChecked, onClick, label)
        Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

@Preview
@Composable
private fun GraphToolbarPreview() {
    NotekeaPreviewThemes {
        GraphToolbar(
            GraphPreviewData.state,
            PreviewPlatformConventions.linux,
            {}
        )
    }
}
