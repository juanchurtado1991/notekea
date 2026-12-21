package app.notekea.ai.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** The size comes from the memory and the GPU, with nothing technical to choose. */
class RecommendModelUseCaseTest {
    private val recommend = RecommendModelUseCase()

    @Test
    fun `the memory alone picks the smallest on 8 GB, the next on 16 GB and the largest on 32 GB`() {
        val sizes = listOf(8, 16, 32, 64).map {
            recommend(
                catalog = ModelCatalogs.catalog,
                hardware = Hardware(memoryGb = it, videoMemoryGb = null)
            ).size
        }

        assertEquals(
            expected = listOf(
                ModelSize.COMPACT,
                ModelSize.STANDARD,
                ModelSize.LARGE,
                ModelSize.LARGE
            ),
            actual = sizes
        )
    }

    @Test
    fun `a GPU that holds a larger model moves the choice up, if the memory carries the rest`() {
        val sixteenWithGpu = Hardware(memoryGb = 16, videoMemoryGb = 8)

        val eightWithGpu = Hardware(memoryGb = 8, videoMemoryGb = 12)

        val sizes = listOf(sixteenWithGpu, eightWithGpu).map {
            recommend(catalog = ModelCatalogs.catalog, hardware = it).size
        }

        assertEquals(
            expected = listOf(ModelSize.LARGE, ModelSize.STANDARD),
            actual = sizes
        )
    }

    @Test
    fun `a computer below every minimum still gets the smallest model`() {
        val size = recommend(
            catalog = ModelCatalogs.catalog,
            hardware = Hardware(memoryGb = 4, videoMemoryGb = null)
        ).size

        assertEquals(expected = ModelSize.COMPACT, actual = size)
    }

    @Test
    fun `a model fits on the CPU or on the GPU, never on a GPU without the memory for the rest`() {
        val fits = listOf(
            Hardware(memoryGb = 32, videoMemoryGb = null),
            Hardware(memoryGb = 16, videoMemoryGb = 8),
            Hardware(memoryGb = 8, videoMemoryGb = 24),
            Hardware(memoryGb = 24, videoMemoryGb = 6)
        ).map { ModelCatalogs.large.fits(hardware = it) }

        assertEquals(
            // Half of it on a 6 GB GPU, the rest in 24 GB of memory: the model runs, more slowly.
            expected = listOf(true, true, false, true),
            actual = fits
        )
    }

    // Review 2026-12-11: a Mac's GPU shares its RAM, so a model fits from its memory with a GPU, as it runs.
    @Test
    fun `a Mac runs a model on its shared GPU from the memory a GPU needs, a PC without one does not`() {
        val mac = Hardware(memoryGb = 24, videoMemoryGb = null, sharesMemoryWithGpu = true)
        val smallMac = Hardware(memoryGb = 8, videoMemoryGb = null, sharesMemoryWithGpu = true)
        val pc = Hardware(memoryGb = 24, videoMemoryGb = null)
        val sixteen = Hardware(memoryGb = 16, videoMemoryGb = null, sharesMemoryWithGpu = true)

        val fits = listOf(mac, smallMac, pc, sixteen).map {
            ModelCatalogs.large.fits(hardware = it)
        }

        assertEquals(
            expected = listOf(true, false, false, false),
            actual = fits
        )
    }

    // The developer, 2026-12-10: the 26B and 31B are offered for powerful computers, not measured, never recommended.
    @Test
    fun `a model Notekea did not measure is never recommended`() {
        val untested = ModelCatalogs.large.copy(size = ModelSize.LARGEST, isTested = false)
        val catalog = ModelCatalogs.catalog.copy(models = ModelCatalogs.catalog.models + untested)

        val size = recommend(
            catalog = catalog,
            hardware = Hardware(memoryGb = 128, videoMemoryGb = 80)
        ).size

        assertEquals(expected = ModelSize.LARGE, actual = size)
    }
}
