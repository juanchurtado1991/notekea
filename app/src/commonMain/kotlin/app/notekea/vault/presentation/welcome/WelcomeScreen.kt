package app.notekea.vault.presentation.welcome

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.platform.WindowCloseGuard
import app.notekea.core.presentation.platform.WindowShortcut
import app.notekea.vault.domain.Vault
import org.koin.compose.viewmodel.koinViewModel

/**
 * Collects [WelcomeViewModel] and renders [WelcomeContent]; the open-folder shortcut works whatever has focus.
 * [onVaultNameChange] reports the open vault's name for the window title; the screens of [openedVaultContent] register
 * with the guard it gets.
 */
@Composable
fun WelcomeScreen(
    onVaultNameChange: (String?) -> Unit,
    openedVaultContent: @Composable (Vault, WindowCloseGuard, onSwitchVault: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WelcomeViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val vaultName = state.openedVault?.name

    LaunchedEffect(vaultName) { onVaultNameChange(vaultName) }

    WindowShortcut(
        state.platformConventions.openFolderShortcut,
        { viewModel.onIntent(WelcomeIntent.OnOpenFolderClick) }
    )

    WelcomeContent(
        state,
        viewModel::onIntent,
        { vault, onSwitchVault -> openedVaultContent(vault, viewModel.openVaultGuard, onSwitchVault) },
        modifier
    )
}

@Preview
@Composable
private fun WelcomeScreenPreview() {
    NotekeaPreviewThemes {
        WelcomeContent(
            WelcomePreviewData.state().copy(recentVaults = WelcomePreviewData.recentVaults),
            {},
            { _, _ -> }
        )
    }
}
