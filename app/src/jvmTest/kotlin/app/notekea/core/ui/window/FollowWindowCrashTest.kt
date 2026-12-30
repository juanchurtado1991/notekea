package app.notekea.core.ui.window

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.platform.WindowCloseGuard
import app.notekea.core.ui.menu.SystemQuit
import com.testbuddy.crash.CrashReport
import java.awt.desktop.QuitResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow

@OptIn(ExperimentalTestApi::class)
class FollowWindowCrashTest {
    private val closeGuard = WindowCloseGuard()
    private val quit = WindowQuit(closeGuard, CoroutineScope(Dispatchers.Main))
    private val crash = MutableStateFlow<CrashReport?>(null)
    private val answers = mutableListOf<String>()

    private val response = object : QuitResponse {
        override fun performQuit() {
            answers += QUIT
        }

        override fun cancelQuit() {
            answers += CANCELLED
        }
    }

    @Test
    fun `the system's quit after a crash never waits for an answer`() = runComposeUiTest {
        setContent { FollowWindowCrash(crash, closeGuard) }
        closeGuard.register(false) { false }
        waitForIdle()
        crash.value = CrashReport("boom", null)
        waitForIdle()

        SystemQuit(quit).onQuit(response)

        waitUntil(timeoutMillis = TIMEOUT) { answers.isNotEmpty() || closeGuard.question != null }
        assertEquals(listOf(QUIT), answers)
    }

    private companion object {
        const val CANCELLED = "cancelled"
        const val QUIT = "quit"
        const val TIMEOUT = 5_000L
    }
}
