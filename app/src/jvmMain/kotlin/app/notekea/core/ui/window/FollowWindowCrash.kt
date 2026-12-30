package app.notekea.core.ui.window

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.notekea.core.designsystem.platform.WindowCloseGuard
import com.testbuddy.crash.CrashReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

@Composable
internal fun FollowWindowCrash(crash: Flow<CrashReport?>, closeGuard: WindowCloseGuard) {
    LaunchedEffect(crash, closeGuard) {
        crash.filterNotNull().first()
        closeGuard.stopAsking()
    }
}
