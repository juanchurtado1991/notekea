package app.notekea.feature.ai.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.download.data.InstallJob
import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.download.domain.DownloadFilesUseCase
import app.notekea.core.download.domain.DownloadStorage
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize
import app.notekea.feature.ai.domain.ActiveModelStore
import app.notekea.feature.ai.domain.ChatModel
import app.notekea.feature.ai.domain.DeleteModelUseCase
import app.notekea.feature.ai.domain.ModelCatalogSource
import app.notekea.feature.ai.domain.ModelFiles
import app.notekea.feature.ai.domain.ModelInstaller
import kotlin.concurrent.Volatile
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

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
        val asked = counted?.files
        counted = null

        job.cancel { size ->
            val model = catalogSource
                .load()
                .modelOf(size)
                ?.file

            // If cancelled just after finishing, the model is now in use and must not be deleted.
            val active = activeModelStore.observe().first()

            // It goes only when it was being downloaded: one that was here before stays, and so when it is not known.
            val isKept =
                model != null &&
                    storage.isInstalled(model) &&
                    (active == size || asked?.contains(model) != true)

            if (!isKept) deleteModel(size, true)
        }
    }

    private data class Counted(val size: ModelSize, val files: List<DownloadFile>)

    fun close() = job.close()
}
