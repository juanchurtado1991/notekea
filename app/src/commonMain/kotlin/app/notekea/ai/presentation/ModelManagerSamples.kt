package app.notekea.ai.presentation

import app.notekea.ai.domain.InstallProgress
import app.notekea.ai.domain.InstallSession
import app.notekea.ai.domain.ModelSize

/** Sample states of Settings → AI model for the previews, on a 16 GB computer. */
internal object ModelManagerSamples {
    val small = ModelRow(
        size = ModelSize.COMPACT,
        name = "Gemma 4 12B · 3 bits",
        downloadBytes = 6_022_684_480,
        isInstalled = false,
        fits = true,
        minimumMemoryGb = 16
    )
    val medium = small.copy(
        size = ModelSize.STANDARD,
        name = "Gemma 4 12B",
        downloadBytes = 6_716_356_800,
        minimumMemoryGb = 32
    )
    val large = small.copy(
        size = ModelSize.LARGE,
        name = "Gemma 4 26B A4B",
        downloadBytes = 14_249_047_104,
        fits = false,
        isTested = false,
        minimumMemoryGb = 48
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
