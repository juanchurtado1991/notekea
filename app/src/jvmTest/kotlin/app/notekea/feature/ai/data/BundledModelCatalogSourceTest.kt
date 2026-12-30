package app.notekea.feature.ai.data

import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.ai.domain.Hardware
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class BundledModelCatalogSourceTest {
    @Test
    fun `the catalog reads the four sizes and the reranker, each pinned and checked`() = runBlocking {
        val catalog = BundledModelCatalogSource(JvmAppDispatchers()).load()
        val files = catalog.models.map { it.file } + catalog.reranker

        assertEquals(ModelSize.entries, catalog.models.map { it.size })

        assertTrue(
            files.all {
                PINNED_URL.matches(it.url) &&
                    it.url.endsWith("/${it.fileName}")
            }
        )

        assertTrue(
            files.all {
                SHA_256.matches(it.sha256) && it.sizeBytes > 0
            }
        )

        assertEquals(listOf(16, 32, 48, 64), catalog.models.map { it.minimumMemoryGb })
    }

    @Test
    fun `the compact model leaves an 8 or a 6 GB card room for the desktop`() = runBlocking {
        val compact = BundledModelCatalogSource(dispatchers = JvmAppDispatchers())
            .load()
            .models
            .first { it.size == ModelSize.COMPACT }

        val layers = listOf(8, 6).map { video ->
            val share = compact.gpuShareOn(Hardware(16, video))

            (LAYERS * share).toInt()
        }

        assertEquals(listOf(42, 30), layers)
    }

    private companion object {
        val PINNED_URL = Regex("https://huggingface\\.co/[\\w.-]+/[\\w.-]+/resolve/[0-9a-f]{40}/[\\w.-]+\\.gguf")
        val SHA_256 = Regex("[0-9a-f]{64}")
        const val LAYERS = 48
    }
}
