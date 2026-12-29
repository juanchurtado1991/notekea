package app.notekea.core.web.domain

import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A download the test moves on ([show], [finish]); cancelled or finished, it has no session, as the real one. */
class FakeBrowserInstaller(initial: BrowserState = BrowserState(BYTES)) : BrowserInstaller {
    private val current = MutableStateFlow(initial)

    override val state = current.asStateFlow()

    override fun check() = Unit

    override fun start() = show(InstallProgress.Downloading(0, BYTES))

    override fun pause() {
        current.value = current.value.let { it.copy(installation = it.installation?.copy(isPaused = true)) }
    }

    override fun cancel() {
        current.value = current.value.copy(installation = null)
    }

    override fun delete() {
        current.value = current.value.copy(isDownloaded = false)
    }

    fun show(progress: InstallProgress) {
        current.value = current.value.copy(installation = InstallSession(Unit, progress))
    }

    fun finish() {
        current.value = current.value.copy(isDownloaded = true, installation = null)
    }

    private companion object {
        const val BYTES = 100L
    }
}
