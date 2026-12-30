package app.notekea.feature.ai.domain

import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.llm.domain.ModelSize
import kotlin.test.Test
import kotlin.test.assertEquals

class ModelSetupTest {
    private val medium = ChatModel(
        ModelSize.STANDARD,
        "Gemma 4 12B",
        DownloadFile(
            "m.gguf",
            "https://example.com/m.gguf",
            1,
            "0"
        ),
        16,
        8,
        4
    )

    @Test
    fun `a GPU that holds the model gets every layer and 4 slots, the CPU 2 from 16 GB and 1 below`() {
        assertEquals(
            listOf(true to 4, false to 2, false to 1, true to 4, false to 1),
            listOf(
                setup(16, 8),
                setup(32, 1),
                setup(8, null),
                setup(16, null, true),
                setup(4, null, true)
            ).map {
                it.onGpu to it.slots
            }
        )
    }

    @Test
    fun `a GPU that holds half the model or more, past what no share makes smaller, takes its share`() {
        assertEquals(listOf(1f, 2f / 3, 0f, 0f), listOf(4, 3, 2, 1).map { setup(16, it).gpuShare })
    }

    @Test
    fun `the model that writes the meetings has room beside it only with the memory of both`() {
        assertEquals(
            listOf(true, false, true, false),
            listOf(setup(18, null), setup(16, null), setup(10, 4), setup(8, 4)).map { it.leavesRoomForSpeech }
        )
    }

    private fun setup(
        memoryGb: Int,
        videoMemoryGb: Int?,
        sharesMemoryWithGpu: Boolean = false
    ): ModelSetup = ModelSetup.of(
        medium,
        Hardware(
            memoryGb,
            videoMemoryGb,
            sharesMemoryWithGpu
        ),
        "m.gguf",
        "r.gguf"
    )
}
