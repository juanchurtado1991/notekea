package app.notekea.feature.ai.domain

import app.notekea.core.common.Outcome
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.FakeDownloadStorage
import app.notekea.core.llm.domain.ModelSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class DeleteModelUseCaseTest {
    private val storage = FakeDownloadStorage()
    private val activeModelStore = FakeActiveModelStore()

    private val deleteModel = DeleteModelUseCase(
        storage,
        activeModelStore,
        FakeModelCatalogSource()
    )

    @Test
    fun `the model in use is deleted with the reranker when it is the last, and none is in use`() = runTest {
        storage.installed += listOf("compact.gguf", "reranker.gguf")
        activeModelStore.kept.value = ModelSize.COMPACT

        deleteModel(ModelSize.COMPACT)

        assertEquals(
            listOf<Any?>(listOf("compact.gguf", "reranker.gguf"), null),
            listOf(storage.deleted, activeModelStore.kept.value)
        )
    }

    @Test
    fun `a model that cannot be deleted stays in use, with its reranker`() = runTest {
        storage.installed += listOf("compact.gguf", "reranker.gguf")
        storage.locked += "compact.gguf"
        activeModelStore.kept.value = ModelSize.COMPACT

        val deleted = deleteModel(ModelSize.COMPACT)

        assertEquals(
            listOf(Outcome.Failure(DownloadError.Storage), emptyList<String>(), ModelSize.COMPACT),
            listOf(deleted, storage.deleted, activeModelStore.kept.value)
        )
    }

    @Test
    fun `the reranker stays for another chat model, and the model in use stays in use`() = runTest {
        storage.installed += listOf("compact.gguf", "standard.gguf", "reranker.gguf")
        activeModelStore.kept.value = ModelSize.COMPACT

        deleteModel(ModelSize.STANDARD)

        assertEquals(
            listOf<Any?>(listOf("standard.gguf"), ModelSize.COMPACT),
            listOf(storage.deleted, activeModelStore.kept.value)
        )
    }

    @Test
    fun `a cancelled installation keeps a finished reranker, even with no chat model left`() = runTest {
        storage.installed += "reranker.gguf"
        storage.partial["compact.gguf"] = 50

        deleteModel(ModelSize.COMPACT, true)

        assertEquals(
            listOf<Any>(listOf("compact.gguf"), setOf("reranker.gguf")),
            listOf(storage.deleted, storage.installed)
        )
    }

    @Test
    fun `a half-downloaded reranker goes even while another chat model is installed`() = runTest {
        storage.installed += listOf("compact.gguf", "standard.gguf")
        storage.partial["reranker.gguf"] = 10

        deleteModel(ModelSize.STANDARD)

        assertEquals(listOf("standard.gguf", "reranker.gguf"), storage.deleted)
    }
}
