package app.notekea.feature.ai.presentation.download

import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize

data class ModelDownloadState(val session: InstallSession<ModelSize>? = null) {
    val fraction: Float? get() = (session?.progress as? InstallProgress.Downloading)?.fraction
}
