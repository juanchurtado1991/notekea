package app.notekea.vault.presentation.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaCard
import app.notekea.core.presentation.designsystem.components.layout.NotekeaScrollArea
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.welcome_recent_title
import org.jetbrains.compose.resources.stringResource

private const val RECENT_ROW_HEIGHT_DP = 52
private const val VISIBLE_RECENTS = 5

@Composable
internal fun RecentVaultsSection(state: WelcomeState, onIntent: (WelcomeIntent) -> Unit) {
    Column(
        Modifier.fillMaxWidth(),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        Text(
            stringResource(Res.string.welcome_recent_title),
            Modifier.padding(horizontal = NotekeaDimensions.SpacingXs),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val scrollState = rememberScrollState()

        NotekeaCard(Modifier.fillMaxWidth()) {
            NotekeaScrollArea(
                scrollState,
                Modifier.heightIn(max = (VISIBLE_RECENTS * RECENT_ROW_HEIGHT_DP).dp)
            ) {
                Column(Modifier.verticalScroll(scrollState)) {
                    RecentRows(state, onIntent)
                }
            }
        }
    }
}

/** One row per recent vault, most recent first. */
@Composable
private fun RecentRows(state: WelcomeState, onIntent: (WelcomeIntent) -> Unit) {
    state.recentVaults.forEach { recentVault ->
        val path = recentVault.vault.path

        key(path) {
            RecentVaultRow(
                recentVault,
                state.platformConventions,
                { onIntent(WelcomeIntent.OnRecentVaultClick(path)) },
                { onIntent(WelcomeIntent.OnLocateVaultClick(path)) },
                { onIntent(WelcomeIntent.OnRemoveRecentVaultClick(path)) },
                !state.isBusy
            )
        }
    }
}

@Preview
@Composable
private fun RecentVaultsSectionPreview() {
    NotekeaPreviewThemes {
        RecentVaultsSection(
            WelcomePreviewData.state().copy(recentVaults = WelcomePreviewData.recentVaults)
        ) {
        }
    }
}
