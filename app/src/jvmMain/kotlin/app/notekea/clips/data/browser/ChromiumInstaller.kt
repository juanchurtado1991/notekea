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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.nio.file.Path
import kotlin.time.Clock

/** [BrowserInstaller] of Google's [build], used only where [installed] finds no browser of the system. */
class ChromiumInstaller internal constructor(
    private val installed: InstalledBrowsers,
    private val build: ChromiumBuild,
    private val archives: ArchiveInstaller,
    dispatchers: AppDispatchers,
    clock: Clock,
    private val sandboxSwitch: Path = Path.of(SANDBOX_SWITCH)
) : BrowserInstaller {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val job = InstallJob<Unit>(dispatchers, clock)
    private val current = MutableStateFlow(BrowserState(build.size, isDownloadable = isDownloadable()))

    override val state: StateFlow<BrowserState> = current.asStateFlow()

    init {
        scope.launch { job.session.collect { showSession() } }
        check()
    }

    // Read as it is written: a browser just installed is never shown as neither there nor under way.
    private fun showSession() = current.update { it.copy(installation = job.session.value) }

    /** The browser pages are read with now; null when there is none. */
    internal fun browser(): BrowserProgram? = installed.first()
        ?: archives.installed(build.archived)?.let { BrowserProgram(SHELL, it, true) }

    // Where AppArmor keeps a program no package installed from closing its pages in a sandbox (Ubuntu does), a browser
    // that is only downloaded does not start.
    private fun isDownloadable(): Boolean = sandboxSwitch.toFile().run { !isFile || readText().trim() != RESTRICTED }

    override fun check() {
        scope.launch { look() }
    }

    private fun look() {
        val installedName = installed.first()?.name
        val isDownloaded = archives.installed(build.archived) != null
        val isDownloadable = isDownloadable()

        current.update {
            it.copy(installedName = installedName, isDownloaded = isDownloaded, isDownloadable = isDownloadable)
        }
    }

    override fun start() {
        job.start(Unit, { archives.install(build.archived) }, ::look)
        showSession()
    }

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
        const val SANDBOX_SWITCH = "/proc/sys/kernel/apparmor_restrict_unprivileged_userns"
        const val RESTRICTED = "1"
    }
}
