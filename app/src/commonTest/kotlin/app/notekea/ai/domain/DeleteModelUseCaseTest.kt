package app.notekea.ai.domain

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A chat model's files deleted by one rule, for Settings' Delete and a cancelled installation alike. */
class DeleteModelUseCaseTest {
    private val storage = FakeModelStorage()
    private val activeModelStore = FakeActiveModelStore()

    private val deleteModel = DeleteModelUseCase(
        storage = storage,
        activeModelStore = activeModelStore,
        catalogSource = FakeModelCatalogSource()
    )

    @Test
    fun `the model in use is deleted with the reranker when it is the last, and none is in use`() =
        runTest {
            storage.installed += listOf("compact.gguf", "reranker.gguf")
            activeModelStore.kept.value = ModelSize.COMPACT

            deleteModel(size = ModelSize.COMPACT)

            assertEquals(
                expected = listOf<Any?>(listOf("compact.gguf", "reranker.gguf"), null),
                actual = listOf(storage.deleted, activeModelStore.kept.value)
            )
        }

    @Test
    fun `the reranker stays for another chat model, and the model in use stays in use`() = runTest {
        storage.installed += listOf("compact.gguf", "standard.gguf", "reranker.gguf")
        activeModelStore.kept.value = ModelSize.COMPACT

        deleteModel(size = ModelSize.STANDARD)

        assertEquals(
            expected = listOf<Any?>(listOf("standard.gguf"), ModelSize.COMPACT),
            actual = listOf(storage.deleted, activeModelStore.kept.value)
        )
    }

    @Test
    fun `a cancelled installation keeps a finished reranker, even with no chat model left`() =
        runTest {
            storage.installed += "reranker.gguf"
            storage.partial["compact.gguf"] = 50

            deleteModel(size = ModelSize.COMPACT, keepsInstalledReranker = true)

            assertEquals(
                expected = listOf<Any>(listOf("compact.gguf"), setOf("reranker.gguf")),
                actual = listOf(storage.deleted, storage.installed)
            )
        }

    // The code review of 2026-12-20 (A4): Settings' Delete kept a half-downloaded reranker while another chat model
    // was installed, which a cancelled installation deleted; unfinished bytes now always go.
    @Test
    fun `a half-downloaded reranker goes even while another chat model is installed`() = runTest {
        storage.installed += listOf("compact.gguf", "standard.gguf")
        storage.partial["reranker.gguf"] = 10

        deleteModel(size = ModelSize.STANDARD)

        assertEquals(
            expected = listOf("standard.gguf", "reranker.gguf"),
            actual = storage.deleted
        )
    }
}
