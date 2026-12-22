package app.notekea.tree.presentation.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.platform.BeforeWindowClose
import app.notekea.core.presentation.platform.KeepBeforeWindowClose
import app.notekea.core.presentation.platform.LocalWindowCloseGuard
import app.notekea.core.presentation.platform.WindowCloseGuard
import app.notekea.core.presentation.platform.WindowCloseQuestion
import kotlinx.coroutines.launch

private const val PREVIEW_TEXT = "A vault's workspace"

/**
 * The life of the vault at [vaultPath] while it is open. Its ViewModels live in a store of their own, cleared when the
 * vault closes, so nothing of it stays in memory. The screens inside save what they hold with [BeforeWindowClose]:
 * their handlers also run before the vault closes, through the function [content] gets.
 */
@Composable
fun VaultScope(
    vaultPath: String,
    content: @Composable (close: (then: () -> Unit) -> Unit) -> Unit
) {
    val store = remember(vaultPath) { ViewModelStore() }

    val owner = remember(store) {
        object : ViewModelStoreOwner {
            override val viewModelStore = store
        }
    }

    val vaultGuard = remember(vaultPath) { WindowCloseGuard() }

    val scope = rememberCoroutineScope()

    val close = remember(vaultGuard) {
        { then: () -> Unit ->
            scope.launch {
                if (vaultGuard.mayClose()) then()
            }

            Unit
        }
    }

    KeepBeforeWindowClose { vaultGuard.beforeClose() }

    DisposableEffect(store) {
        onDispose { store.clear() }
    }

    CompositionLocalProvider(
        LocalViewModelStoreOwner provides owner,
        LocalWindowCloseGuard provides vaultGuard
    ) { content(close) }

    WindowCloseQuestion(vaultGuard)
}

@Preview
@Composable
private fun VaultScopePreview() {
    NotekeaPreviewThemes {
        VaultScope(PREVIEW_TEXT) { Text(PREVIEW_TEXT) }
    }
}
