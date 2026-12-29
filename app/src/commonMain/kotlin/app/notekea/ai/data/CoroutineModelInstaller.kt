package app.notekea.ai.data

import app.notekea.ai.domain.ActiveModelStore
import app.notekea.ai.domain.ChatModel
import app.notekea.ai.domain.DeleteModelUseCase
import app.notekea.ai.domain.ModelCatalogSource
import app.notekea.ai.domain.ModelFiles
import app.notekea.ai.domain.ModelInstaller
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.download.data.InstallJob
import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.download.domain.DownloadFilesUseCase
import app.notekea.core.download.domain.DownloadStorage
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlin.concurrent.Volatile
import kotlin.time.Clock

/** [ModelInstaller] on an [InstallJob]: a chat model with its reranker, in use once installed. */
class CoroutineModelInstaller(
    private val downloadFiles: DownloadFilesUseCase,
    private val deleteModel: DeleteModelUseCase,
    private val catalogSource: ModelCatalogSource,
    private val storage: DownloadStorage,
    private val activeModelStore: ActiveModelStore,
    dispatchers: AppDispatchers,
    clock: Clock
) : ModelInstaller {
    private val job = InstallJob<ModelSize>(dispatchers, clock)

    @Volatile
    private var counted: Counted? = null

    override val session: StateFlow<InstallSession<ModelSize>?> = job.session

    override fun start(model: ChatModel) {
        val resumed = counted?.takeIf { it.size == model.size }?.files

        job.start(model.size, { filesOf(model, resumed) }) {
            activeModelStore.save(model.size)
            counted = null
        }
    }

    private suspend fun filesOf(model: ChatModel, resumed: List<DownloadFile>?): Flow<InstallProgress> {
        val reranker = catalogSource.load().reranker
        val files = resumed ?: ModelFiles.missing(storage, model, reranker)
        counted = Counted(model.size, files)
        return downloadFiles(ModelFiles.of(model, reranker), files)
    }

    override fun pause() = job.pause()

    override fun cancel() {
        counted = null

        job.cancel { size ->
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
    fun close() = job.close()
}
