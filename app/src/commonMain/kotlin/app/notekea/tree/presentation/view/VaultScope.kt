package app.notekea.tree.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import app.notekea.core.presentation.platform.BeforeWindowClose
import app.notekea.core.presentation.platform.KeepBeforeWindowClose
import app.notekea.core.presentation.platform.LocalWindowCloseGuard
import app.notekea.core.presentation.platform.WindowCloseGuard
import app.notekea.core.presentation.platform.WindowCloseQuestion

/**
 * The life of the vault at [vaultPath] while it is open. Its ViewModels live in a store of their own, cleared when the
 * vault closes, so nothing of it stays in memory. The screens inside save what they hold with [BeforeWindowClose]:
 * their handlers are kept in [vaultGuard], which is asked before the vault closes and with the window's own.
 */
@Composable
fun VaultScope(
    vaultPath: String,
    vaultGuard: WindowCloseGuard,
    content: @Composable () -> Unit
) {
    val store = remember(vaultPath) { ViewModelStore() }

    val owner = remember(store) {
        object : ViewModelStoreOwner {
            override val viewModelStore = store
        }
    }

    KeepBeforeWindowClose(vaultGuard)

    DisposableEffect(store) {
        onDispose { store.clear() }
    }

    CompositionLocalProvider(
        LocalViewModelStoreOwner provides owner,
        LocalWindowCloseGuard provides vaultGuard,
        content = content
    )

    WindowCloseQuestion(vaultGuard)
}
