package app.notekea.ai.data

import app.notekea.ai.domain.ActiveModelStore
import app.notekea.ai.domain.ChatModel
import app.notekea.ai.domain.DeleteModelUseCase
import app.notekea.ai.domain.InstallModelUseCase
import app.notekea.ai.domain.InstallProgress
import app.notekea.ai.domain.InstallSession
import app.notekea.ai.domain.ModelCatalogSource
import app.notekea.ai.domain.ModelError
import app.notekea.ai.domain.ModelFile
import app.notekea.ai.domain.ModelFiles
import app.notekea.ai.domain.ModelInstaller
import app.notekea.ai.domain.ModelSize
import app.notekea.ai.domain.ModelStorage
import app.notekea.core.domain.AppDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okio.IOException
import kotlin.time.Clock

/**
 * [ModelInstaller] on a coroutine of its own scope, which outlives every window and dialog until [close]. Pausing
 * cancels the coroutine and keeps the downloaded bytes, so starting the same model again resumes it.
 */
class CoroutineModelInstaller(
    private val install: InstallModelUseCase,
    private val deleteModel: DeleteModelUseCase,
    private val catalogSource: ModelCatalogSource,
    private val storage: ModelStorage,
    private val activeModelStore: ActiveModelStore,
    dispatchers: AppDispatchers,
    private val clock: Clock
) : ModelInstaller {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val current = MutableStateFlow<InstallSession?>(null)
    private val job = MutableStateFlow<Job?>(null)
    private val counted = MutableStateFlow<Counted?>(null)

    override val session: StateFlow<InstallSession?> = current.asStateFlow()

    override fun start(model: ChatModel) {
        val previous = job.value

        val resumed = counted.value?.takeIf { it.size == model.size }?.files

        current.value =
            InstallSession(
                model.size,
                InstallProgress.Downloading(0, 0)
            )

        job.value = scope.launch {
            previous?.cancelAndJoin()

            // Review 2026-12-11: a disk error outside the download (the models folder not writable) ended the job
            // with no Failed, and the installation showed 0 % forever.
            try {
                installWithSpeed(model, resumed)
            } catch (_: IOException) {
                current.update {
                    it?.copy(progress = InstallProgress.Failed(ModelError.Storage))
                }
            }
        }
    }

    private suspend fun installWithSpeed(model: ChatModel, resumed: List<ModelFile>?) {
        val reranker = catalogSource.load().reranker

        val files = resumed ?: ModelFiles.missing(storage, model, reranker)

        counted.value = Counted(model.size, files)

        val speed = DownloadSpeedMeter(clock)

        install(model = model, reranker = reranker, counted = files).collect { progress ->
            val measured = (progress as? InstallProgress.Downloading)
                ?.let { it.copy(bytesPerSecond = speed.measure(it.doneBytes)) }
                ?: progress

            current.update { it?.copy(progress = measured) }

            if (progress == InstallProgress.Installed) {
                activeModelStore.save(model.size)
                counted.value = null
                current.value = null
            }
        }
    }

    override fun pause() {
        job.value?.cancel()
        current.update { it?.copy(isPaused = true) }
    }

    override fun cancel() {
        val size = current.value?.size ?: return

        val previous = job.value
        current.value = null
        counted.value = null

        job.value = scope.launch {
            previous?.cancelAndJoin()

            val model = catalogSource
                .load()
                .models
                .firstOrNull { it.size == size }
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
        val files: List<ModelFile>
    )

    /** Stops every download, keeping their bytes; the installer is not used after it. */
    fun close() {
        scope.cancel()
    }
}
