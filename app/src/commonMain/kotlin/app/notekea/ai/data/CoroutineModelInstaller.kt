package app.notekea.ai.data

import app.notekea.ai.domain.ActiveModelStore
import app.notekea.ai.domain.ChatModel
import app.notekea.ai.domain.DeleteModelUseCase
import app.notekea.ai.domain.InstallSession
import app.notekea.ai.domain.ModelCatalogSource
import app.notekea.ai.domain.ModelFiles
import app.notekea.ai.domain.ModelInstaller
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.download.data.DownloadSpeedMeter
import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.download.domain.DownloadFilesUseCase
import app.notekea.core.download.domain.DownloadStorage
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.llm.domain.ModelSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.concurrent.Volatile
import kotlin.time.Clock

/**
 * [ModelInstaller] on a coroutine scope of its own that outlives every window until [close]. Pausing keeps the
 * downloaded bytes, so starting the same model again resumes it.
 */
class CoroutineModelInstaller(
    private val downloadFiles: DownloadFilesUseCase,
    private val deleteModel: DeleteModelUseCase,
    private val catalogSource: ModelCatalogSource,
    private val storage: DownloadStorage,
    private val activeModelStore: ActiveModelStore,
    dispatchers: AppDispatchers,
    private val clock: Clock
) : ModelInstaller {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val current = MutableStateFlow<InstallSession?>(null)

    @Volatile
    private var job: Job? = null

    @Volatile
    private var counted: Counted? = null

    override val session: StateFlow<InstallSession?> = current.asStateFlow()

    override fun start(model: ChatModel) {
        val previous = job

        val resumed = counted?.takeIf { it.size == model.size }?.files

        current.value =
            InstallSession(
                model.size,
                InstallProgress.Downloading(0, 0)
            )

        job = scope.launch {
            previous?.cancelAndJoin()
            installWithSpeed(model, resumed)
        }
    }

    // An installation paused or replaced writes nothing: the session shown is no longer its own.
    private suspend fun show(progress: InstallProgress) {
        currentCoroutineContext().ensureActive()
        current.update { it?.copy(progress = progress) }
    }

    private suspend fun installWithSpeed(model: ChatModel, resumed: List<DownloadFile>?) {
        val reranker = catalogSource.load().reranker

        val files = resumed ?: ModelFiles.missing(storage, model, reranker)

        counted = Counted(model.size, files)

        val speed = DownloadSpeedMeter(clock)

        downloadFiles(files = ModelFiles.of(model, reranker), counted = files).collect { progress ->
            val measured = (progress as? InstallProgress.Downloading)
                ?.let { it.copy(bytesPerSecond = speed.measure(it.doneBytes)) }
                ?: progress

            show(measured)

            if (progress == InstallProgress.Installed) {
                activeModelStore.save(model.size)
                counted = null
                current.value = null
            }
        }
    }

    override fun pause() {
        job?.cancel()
        current.update { it?.copy(isPaused = true) }
    }

    override fun cancel() {
        val size = current.value?.size ?: return

        val previous = job
        current.value = null
        counted = null

        job = scope.launch {
            previous?.cancelAndJoin()

            val model = catalogSource
                .load()
                .modelOf(size)
                ?.file

            // Cancelled a moment after it finished: the model is the one in use now, and is not deleted under it.
            val active = activeModelStore.observe().first()

            val isInUse =
                active == size &&
                    model != null &&
                    storage.isInstalled(model)

            if (!isInUse) deleteModel(size, true)
        }
    }

    /** The files an installation of [size] counted when it began, kept while it is paused or failed. */
    private data class Counted(
        val size: ModelSize,
        val files: List<DownloadFile>
    )

    /** Stops every download, keeping their bytes; the installer is not used after it. */
    fun close() {
        scope.cancel()
    }
}
