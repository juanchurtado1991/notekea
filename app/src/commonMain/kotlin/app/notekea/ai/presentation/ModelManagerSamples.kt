package app.notekea.ai.presentation

import app.notekea.ai.domain.InstallProgress
import app.notekea.ai.domain.InstallSession
import app.notekea.ai.domain.ModelSize

/** Sample states of Settings → AI model for the previews, on a 16 GB computer. */
internal object ModelManagerSamples {
    val small = ModelRow(
        size = ModelSize.COMPACT,
        name = "Gemma 4 E2B",
        downloadBytes = 2_620_370_976,
        isInstalled = false,
        fits = true,
        minimumMemoryGb = 8
    )
    val medium = small.copy(
        size = ModelSize.STANDARD,
        name = "Gemma 4 E4B",
        downloadBytes = 4_215_695_776,
        minimumMemoryGb = 16
    )
    val large = small.copy(
        size = ModelSize.LARGE,
        name = "Gemma 4 12B",
        downloadBytes = 6_716_356_800,
        fits = false,
        minimumMemoryGb = 32
    )

    val notInstalled = ModelManagerState(
        isLoading = false,
        memoryGb = 16,
        models = listOf(small, medium, large),
        recommended = ModelSize.STANDARD,
        rerankerBytes = 438_376_864,
        folder = "/home/me/.local/share/notekea/models"
    )
    val downloading = notInstalled.copy(
        session = InstallSession(
            size = ModelSize.STANDARD,
            progress = InstallProgress.Downloading(
                doneBytes = 1_940_000_000,
                totalBytes = 3_179_314_752,
                bytesPerSecond = 24_500_000
            )
        )
    )
    val inUse = notInstalled.copy(
        models = listOf(small, medium.copy(isInstalled = true), large),
        active = ModelSize.STANDARD,
        isRerankerInstalled = true,
        isOtherSizesShown = true
    )
}
