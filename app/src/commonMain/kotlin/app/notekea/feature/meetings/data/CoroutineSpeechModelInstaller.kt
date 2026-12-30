package app.notekea.feature.meetings.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.download.data.InstallJob
import app.notekea.core.download.domain.DownloadFilesUseCase
import app.notekea.core.download.domain.DownloadStorage
import app.notekea.feature.meetings.domain.SpeechModelInstaller
import app.notekea.feature.meetings.domain.SpeechModelState
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CoroutineSpeechModelInstaller(
    private val downloadFiles: DownloadFilesUseCase,
    private val storage: DownloadStorage,
    dispatchers: AppDispatchers,
    clock: Clock
) : SpeechModelInstaller {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val job = InstallJob<Unit>(dispatchers, clock)
    private val current = MutableStateFlow(SpeechModelState(SpeechModel.files.sumOf { it.sizeBytes }))

    override val state: StateFlow<SpeechModelState> = current.asStateFlow()

    init {
        scope.launch { job.session.collect { showSession() } }
        scope.launch { look() }
    }

    // Read as written, so a model just installed never shows as neither present nor under way.
    private fun showSession() = current.update { it.copy(installation = job.session.value) }

    private suspend fun look() {
        val isInstalled = SpeechModel.files.all { storage.isInstalled(it) }
        current.update { it.copy(isInstalled = isInstalled) }
    }

    override fun start() {
        job.start(Unit, { downloadFiles(SpeechModel.files) }, ::look)
        showSession()
    }

    override fun pause() = job.pause()

    override fun cancel() = job.cancel { deleteFiles() }

    override fun delete() {
        scope.launch { deleteFiles() }
    }

    private suspend fun deleteFiles() {
        SpeechModel.files.forEach { storage.delete(it) }
        look()
    }

    fun close() {
        job.close()
        scope.cancel()
    }
}
