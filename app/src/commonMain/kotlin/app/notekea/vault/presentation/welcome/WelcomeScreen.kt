package app.notekea.vault.presentation.welcome

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.platform.WindowCloseGuard
import app.notekea.core.presentation.platform.WindowShortcut
import app.notekea.vault.domain.Vault
import org.koin.compose.viewmodel.koinViewModel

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
