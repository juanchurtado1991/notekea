package app.notekea.feature.meetings.domain

import app.notekea.core.download.domain.InstallSession

/** [isInstalled] is null until it is known. */
data class SpeechModelState(
    val downloadBytes: Long,
    val isInstalled: Boolean? = null,
    val installation: InstallSession<Unit>? = null
)
