package app.notekea.core.web.domain

import app.notekea.core.download.domain.InstallSession

data class BrowserState(
    val downloadBytes: Long,
    val installedName: String? = null,
    val isDownloaded: Boolean = false,
    val isDownloadable: Boolean = true,
    val installation: InstallSession<Unit>? = null
) {
    val isReady: Boolean get() = installedName != null || isDownloaded
}
