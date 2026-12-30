package app.notekea.autotest

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.testbuddy.CaseFolders

@Composable
fun NotekeaCase(folders: CaseFolders) {
    var launch by remember { mutableIntStateOf(0) }

    key(launch) {
        val app = remember { CaseApp(folders.appData, folders.data) }

        val quit = remember { CaseApps.register(app) }

        LaunchedEffect(quit.isRequested) {
            if (!quit.isRequested) return@LaunchedEffect
            app.closeGuard.beforeClose()
            app.close()
            quit.whileClosed()
            launch++
        }

        DisposableEffect(app) {
            onDispose {
                CaseApps.unregister(app)
                app.close()
            }
        }

        app.Content()
    }
}
