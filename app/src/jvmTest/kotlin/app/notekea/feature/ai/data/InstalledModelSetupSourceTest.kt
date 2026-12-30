package app.notekea.feature.ai.data

import app.notekea.core.download.data.DownloadFolder
import app.notekea.core.download.domain.FakeDownloadStorage
import app.notekea.core.llm.domain.LlmError
import app.notekea.feature.ai.domain.FakeActiveModelStore
import app.notekea.feature.ai.domain.FakeHardwareProbe
import app.notekea.feature.ai.domain.FakeModelCatalogSource
import app.notekea.feature.ai.domain.Hardware
import app.notekea.feature.ai.domain.RecommendModelUseCase
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class InstalledModelSetupSourceTest {
    @Test
    fun `with no model yet, a computer that can run none lacks memory, not a model`() = runTest {
        val errors = listOf(4, 16).map { memoryGb ->
            InstalledModelSetupSource(
                FakeActiveModelStore(),
                FakeModelCatalogSource(),
                FakeDownloadStorage(),
                FakeHardwareProbe(Hardware(memoryGb, null)),
                DownloadFolder(Path.of("models")),
                RecommendModelUseCase()
            ).current().errorOrNull()
        }

        assertEquals(listOf<LlmError?>(LlmError.NotEnoughMemory, LlmError.NoModel), errors)
    }

    @Test
    fun `a model in use that no longer fits is told apart from a computer that fits none`() = runTest {
        val catalog = FakeModelCatalogSource().load()
        val largest = catalog.models.maxBy { it.minimumMemoryGb }
        val smallest = catalog.models.minBy { it.minimumMemoryGb }

        val storage = FakeDownloadStorage().apply {
            installed += listOf(largest.file.fileName, catalog.reranker.fileName)
        }

        val errors = listOf(smallest.minimumMemoryGb, 1).map { memoryGb ->
            InstalledModelSetupSource(
                FakeActiveModelStore(largest.size),
                FakeModelCatalogSource(catalog),
                storage,
                FakeHardwareProbe(Hardware(memoryGb, null)),
                DownloadFolder(Path.of("models")),
                RecommendModelUseCase()
            ).current().errorOrNull()
        }

        assertEquals(listOf<LlmError?>(LlmError.ModelTooLarge, LlmError.NotEnoughMemory), errors)
    }
}
