package app.notekea.ai.data

import app.notekea.ai.domain.Hardware
import app.notekea.ai.domain.ModelSize
import app.notekea.core.data.JvmAppDispatchers
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The bundled catalog has the four sizes, pinned to a commit and with their SHA-256. */
class BundledModelCatalogSourceTest {
    @Test
    fun `the catalog reads the four sizes and the reranker, each pinned and checked`() =
        runBlocking {
            val catalog = BundledModelCatalogSource(dispatchers = JvmAppDispatchers()).load()
            val files = catalog.models.map { it.file } + catalog.reranker

            assertEquals(
                expected = ModelSize.entries,
                actual = catalog.models.map { it.size }
            )

            assertTrue(
                actual = files.all {
                    PINNED_URL.matches(input = it.url) &&
                        it.url.endsWith(suffix = "/${it.fileName}")
                }
            )

            assertTrue(
                actual = files.all {
                    SHA_256.matches(input = it.sha256) && it.sizeBytes > 0
                }
            )

            assertEquals(
                expected = listOf(16, 32, 48, 64),
                actual = catalog.models.map { it.minimumMemoryGb }
            )
        }

    // Measured on the 12B at 3 bits, 2026-12-11: all 48 layers took 8.2 GB, 34 took 6.0 GB, with ~0.4 GB the desktop's.
    // On an 8 GB card all of them did not fit, nor 34 on a 6 GB one.
    @Test
    fun `the compact model leaves an 8 or a 6 GB card room for the desktop`() = runBlocking {
        val compact = BundledModelCatalogSource(dispatchers = JvmAppDispatchers())
            .load()
            .models
            .first { it.size == ModelSize.COMPACT }

        val layers = listOf(8, 6).map { video ->
            val share = compact.gpuShareOn(
                hardware = Hardware(memoryGb = 16, videoMemoryGb = video)
            )

            (LAYERS * share).toInt()
        }

        assertEquals(
            expected = listOf(42, 30),
            actual = layers
        )
    }

    private companion object {
        val PINNED_URL = Regex(
            pattern = "https://huggingface\\.co/[\\w.-]+/[\\w.-]+/resolve/[0-9a-f]{40}/[\\w.-]+\\.gguf"
        )
        val SHA_256 = Regex(pattern = "[0-9a-f]{64}")
        const val LAYERS = 48
    }
}
