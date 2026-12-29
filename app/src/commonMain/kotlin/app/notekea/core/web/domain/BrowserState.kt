package app.notekea.core.web.domain

import app.notekea.core.download.domain.InstallSession

/**
 * What pages can be read with: a browser of the system, [installedName], or else the one Notekea downloads, of
 * [downloadBytes], unless the system would not run it ([isDownloadable]). [installation] is its download under way.
 */
data class BrowserState(
    val downloadBytes: Long,
    val installedName: String? = null,
    val isDownloaded: Boolean = false,
    val isDownloadable: Boolean = true,
    val installation: InstallSession<Unit>? = null
) {
    val isReady: Boolean get() = installedName != null || isDownloaded
}
