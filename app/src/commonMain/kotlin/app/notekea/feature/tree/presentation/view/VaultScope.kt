package app.notekea.feature.tree.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import app.notekea.core.designsystem.platform.KeepBeforeWindowClose
import app.notekea.core.designsystem.platform.LocalWindowCloseGuard
import app.notekea.core.designsystem.platform.WindowCloseGuard
import app.notekea.core.ui.window.WindowCloseQuestion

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
