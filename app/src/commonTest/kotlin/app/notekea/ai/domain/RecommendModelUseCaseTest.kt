package app.notekea.ai.domain

import app.notekea.core.llm.domain.ModelSize
import kotlin.test.Test
import kotlin.test.assertEquals

/** The size comes from the memory and the GPU, with nothing technical to choose. */
class RecommendModelUseCaseTest {
    private val recommend = RecommendModelUseCase()

    @Test
    fun `the memory alone picks the smallest on 8 GB, the next on 16 GB and the largest on 32 GB`() {
        val sizes = listOf(8, 16, 32, 64).map {
            recommend(
                ModelCatalogs.catalog,
                Hardware(it, null)
            ).size
        }

        assertEquals(
            listOf(
                ModelSize.COMPACT,
                ModelSize.STANDARD,
                ModelSize.LARGE,
                ModelSize.LARGE
            ),
            sizes
        )
    }

    @Test
    fun `a GPU that holds a larger model moves the choice up, if the memory carries the rest`() {
        val sixteenWithGpu = Hardware(16, 8)

        val eightWithGpu = Hardware(8, 12)

        val sizes = listOf(sixteenWithGpu, eightWithGpu).map {
            recommend(ModelCatalogs.catalog, it).size
        }

        assertEquals(
            listOf(ModelSize.LARGE, ModelSize.STANDARD),
            sizes
        )
    }

    @Test
    fun `a computer below every minimum still gets the smallest model`() {
        val size = recommend(
            ModelCatalogs.catalog,
            Hardware(4, null)
        ).size

        assertEquals(ModelSize.COMPACT, size)
    }

    @Test
    fun `a model fits on the CPU or on the GPU, never on a GPU without the memory for the rest`() {
        val fits = listOf(
            Hardware(32, null),
            Hardware(16, 8),
            Hardware(8, 24),
            Hardware(24, 6)
        ).map { ModelCatalogs.large.fits(it) }

        assertEquals(
            // Half of it on a 6 GB GPU, the rest in 24 GB of memory: the model runs, more slowly.
            listOf(true, true, false, true),
            fits
        )
    }

    // Review 2026-12-11: a Mac's GPU shares its RAM, so a model fits from its memory with a GPU, as it runs.
    @Test
    fun `a Mac runs a model on its shared GPU from the memory a GPU needs, a PC without one does not`() {
        val mac = Hardware(24, null, true)
        val smallMac = Hardware(8, null, true)
        val pc = Hardware(24, null)
        val sixteen = Hardware(16, null, true)

        val fits = listOf(mac, smallMac, pc, sixteen).map {
            ModelCatalogs.large.fits(it)
        }

        assertEquals(
            listOf(true, false, false, false),
            fits
        )
    }

    // The developer, 2026-12-10: the 26B and 31B are offered for powerful computers, not measured, never recommended.
    @Test
    fun `a model Notekea did not measure is never recommended`() {
        val untested = ModelCatalogs.large.copy(ModelSize.LARGEST, isTested = false)
        val catalog = ModelCatalogs.catalog.copy(ModelCatalogs.catalog.models + untested)

        val size = recommend(
            catalog,
            Hardware(128, 80)
        ).size

        assertEquals(ModelSize.LARGE, size)
    }
}
