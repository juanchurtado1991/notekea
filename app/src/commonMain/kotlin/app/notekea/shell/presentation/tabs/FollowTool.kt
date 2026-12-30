package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.notekea.core.presentation.BaseViewModel

@Composable
internal fun <I, E> FollowTool(
    viewModel: BaseViewModel<*, I, E>,
    vault: Any,
    isShown: Boolean,
    onVault: () -> I,
    onShown: (Boolean) -> I,
    onEffect: suspend (E) -> Unit
) {
    LaunchedEffect(viewModel, vault) { viewModel.onIntent(onVault()) }

    LaunchedEffect(viewModel, isShown) { viewModel.onIntent(onShown(isShown)) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { onEffect(it) }
    }
}
