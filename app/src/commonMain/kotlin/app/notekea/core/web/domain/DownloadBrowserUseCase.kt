package app.notekea.core.web.domain

import app.notekea.core.download.domain.InstallProgress
import kotlinx.coroutines.flow.first

class DownloadBrowserUseCase(private val installer: BrowserInstaller) {
    suspend operator fun invoke(): Boolean {
        installer.start()

        return installer.state
            .first { it.isReady || it.installation == null || it.installation.progress is InstallProgress.Failed }
            .isReady
    }
}
