package app.notekea.ai.presentation

import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize

/** The installation of a chat model as the status bar shows it: the [session] under way, paused or failed, if any. */
data class ModelDownloadState(val session: InstallSession<ModelSize>? = null) {
    /** The part downloaded, from 0 to 1, while the files arrive. */
    val fraction: Float? get() = (session?.progress as? InstallProgress.Downloading)?.fraction
}
