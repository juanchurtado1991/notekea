package app.notekea.core.download.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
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
import kotlin.concurrent.Volatile
import kotlin.time.Clock

/**
 * One installation at a time, on a coroutine scope of its own that outlives every window until [close]. Pausing keeps
 * the downloaded bytes, so starting the same item again resumes it.
 */
class InstallJob<T : Any>(dispatchers: AppDispatchers, private val clock: Clock) {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val current = MutableStateFlow<InstallSession<T>?>(null)

    @Volatile
    private var job: Job? = null

    /** The installation under way or paused, or the last one that failed; null when there is none. */
    val session: StateFlow<InstallSession<T>?> = current.asStateFlow()

    /** Installs [item] as [install] does, in place of what was being installed; [onInstalled] before it is told. */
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

    // An installation paused or replaced writes nothing: the session shown is no longer its own.
    private suspend fun show(progress: InstallProgress) {
        currentCoroutineContext().ensureActive()
        current.update { it?.copy(progress = progress) }
    }

    /** Stops the download and keeps its bytes for [start]. */
    fun pause() {
        job?.cancel()
        current.update { it?.copy(isPaused = true) }
    }

    /** Stops the installation, and then does away with what it downloaded, as [discard] does. */
    fun cancel(discard: suspend (T) -> Unit) {
        val item = current.value?.item ?: return
        val previous = job
        current.value = null

        job = scope.launch {
            previous?.cancelAndJoin()
            discard(item)
        }
    }

    /** Stops every download, keeping their bytes; the job is not used after it. */
    fun close() {
        scope.cancel()
    }
}
