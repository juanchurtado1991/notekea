package app.notekea.core.ui.window

import app.notekea.core.designsystem.platform.WindowCloseGuard
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

class WindowQuit(private val closeGuard: WindowCloseGuard, private val scope: CoroutineScope) {
    @Volatile
    private var guardRun = newRun()

    fun request(then: () -> Unit, onKeptOpen: () -> Unit = {}) {
        scope.launch {
            val run = guardRun
            if (run.await()) return@launch then()
            if (guardRun === run) guardRun = newRun()
            onKeptOpen()
        }
    }

    /** Blocks: the JVM is ending and waits for nothing else. */
    fun finishBeforeShutdown() {
        runBlocking {
            withTimeoutOrNull(SHUTDOWN_WAIT) { guardRun.join() }
        }
    }

    private fun newRun(): Deferred<Boolean> = scope.async(start = CoroutineStart.LAZY) { closeGuard.mayClose() }

    private companion object {
        val SHUTDOWN_WAIT = 4.seconds
    }
}
