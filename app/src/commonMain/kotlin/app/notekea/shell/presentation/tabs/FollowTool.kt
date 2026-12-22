package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.notekea.core.presentation.BaseViewModel

/**
 * What a tool's tab follows while the vault is open: the [vault]'s files, told with [onVault] when they change, and
 * whether the tab shows. What the tool asks of the window goes to [onEffect].
 */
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
