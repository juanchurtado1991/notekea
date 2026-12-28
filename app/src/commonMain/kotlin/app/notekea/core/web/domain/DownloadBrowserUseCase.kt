package app.notekea.core.web.domain

import app.notekea.core.download.domain.InstallProgress
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first

/** Downloads the browser and waits, through its pauses, for what became of it: true once pages can be read. */
class DownloadBrowserUseCase(private val installer: BrowserInstaller) {
    suspend operator fun invoke(): Boolean {
        installer.start()

        return installer.state
            .dropWhile { !it.isReady && it.installation?.progress !is InstallProgress.Downloading }
            .first { it.isReady || it.installation == null || it.installation.progress is InstallProgress.Failed }
            .isReady
    }
}
