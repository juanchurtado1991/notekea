package app.notekea.feature.ai.domain

import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize
import kotlinx.coroutines.flow.StateFlow

interface ModelInstaller {
    val session: StateFlow<InstallSession<ModelSize>?>

    fun start(model: ChatModel)

    fun pause()

    fun cancel()
}
