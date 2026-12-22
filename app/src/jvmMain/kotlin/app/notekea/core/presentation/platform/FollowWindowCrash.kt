package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.testbuddy.crash.CrashReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/** Once a window fails ([crash]), [closeGuard] stops asking in it, whichever way Notekea ends ([WindowQuit]). */
@Composable
internal fun FollowWindowCrash(crash: Flow<CrashReport?>, closeGuard: WindowCloseGuard) {
    LaunchedEffect(crash, closeGuard) {
        crash.filterNotNull().first()
        closeGuard.stopAsking()
    }
}
