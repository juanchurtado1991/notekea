package app.notekea.core.download.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import kotlin.concurrent.Volatile
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class InstallJob<T : Any>(dispatchers: AppDispatchers, private val clock: Clock) {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val current = MutableStateFlow<InstallSession<T>?>(null)

    @Volatile
    private var job: Job? = null

    val session: StateFlow<InstallSession<T>?> = current.asStateFlow()

    fun start(item: T, install: suspend () -> Flow<InstallProgress>, onInstalled: suspend () -> Unit) {
        val previous = job
        current.value = InstallSession(item, InstallProgress.Downloading(0, 0))

        job = scope.launch {
            previous?.cancelAndJoin()
            val speed = DownloadSpeedMeter(clock)

            install().collect { progress ->
                val measured = (progress as? InstallProgress.Downloading)
                    ?.let { it.copy(bytesPerSecond = speed.measure(it.doneBytes)) }
                    ?: progress

                show(measured)

                if (progress == InstallProgress.Installed) {
                    onInstalled()
                    current.value = null
                }
            }
        }
    }

    // A paused or replaced installation must not write to the session.
    private suspend fun show(progress: InstallProgress) {
        currentCoroutineContext().ensureActive()
        current.update { it?.copy(progress = progress) }
    }

    fun pause() {
        job?.cancel()
        current.update { it?.copy(isPaused = true) }
    }

    fun cancel(discard: suspend (T) -> Unit) {
        val item = current.value?.item ?: return
        val previous = job
        current.value = null

        job = scope.launch {
            previous?.cancelAndJoin()
            discard(item)
        }
    }

    fun close() {
        scope.cancel()
    }
}
