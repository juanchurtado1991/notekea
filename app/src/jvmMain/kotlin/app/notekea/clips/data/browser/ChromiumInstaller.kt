package app.notekea.clips.data.browser

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.download.data.ArchiveInstaller
import app.notekea.core.download.data.InstallJob
import app.notekea.core.web.domain.BrowserInstaller
import app.notekea.core.web.domain.BrowserState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

/** [BrowserInstaller] of Google's [build], used only where [installed] finds no browser of the system. */
class ChromiumInstaller internal constructor(
    private val installed: InstalledBrowsers,
    private val build: ChromiumBuild,
    private val archives: ArchiveInstaller,
    dispatchers: AppDispatchers,
    clock: Clock
) : BrowserInstaller {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val job = InstallJob<Unit>(dispatchers, clock)
    private val found = MutableStateFlow(BrowserState(build.size))

    override val state: StateFlow<BrowserState> = combine(found, job.session) { state, session ->
        state.copy(installation = session)
    }.stateIn(scope, SharingStarted.Eagerly, found.value)

    init {
        check()
    }

    /** The browser pages are read with now; null when there is none. */
    internal fun browser(): BrowserProgram? = installed.first()
        ?: archives.installed(build.archived)?.let { BrowserProgram(SHELL, it, true) }

    override fun check() {
        scope.launch { look() }
    }

    private fun look() {
        found.value = found.value.copy(
            installedName = installed.first()?.name,
            isDownloaded = archives.installed(build.archived) != null
        )
    }

    override fun start() = job.start(Unit, { archives.install(build.archived) }, ::look)

    override fun pause() = job.pause()

    override fun cancel() = job.cancel { archives.delete() }

    override fun delete() {
        scope.launch {
            archives.delete()
            look()
        }
    }

    /** Stops a download, keeping its bytes; the installer is not used after it. */
    fun close() {
        job.close()
        scope.cancel()
    }

    private companion object {
        const val SHELL = "Chrome Headless Shell"
    }
}
