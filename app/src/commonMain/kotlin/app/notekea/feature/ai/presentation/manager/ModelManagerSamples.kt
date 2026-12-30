package app.notekea.feature.ai.presentation.manager

import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize

internal object ModelManagerSamples {
    val small = ModelRow(
        ModelSize.COMPACT,
        "Gemma 4 12B · 3 bits",
        6_022_684_480,
        false,
        true,
        16
    )
    val medium = small.copy(
        ModelSize.STANDARD,
        "Gemma 4 12B",
        6_716_356_800,
        minimumMemoryGb = 32
    )
    val large = small.copy(
        ModelSize.LARGE,
        "Gemma 4 26B A4B",
        14_249_047_104,
        fits = false,
        isTested = false,
        minimumMemoryGb = 48
    )

    val notInstalled = ModelManagerState(
        false,
        memoryGb = 16,
        models = listOf(small, medium, large),
        recommended = ModelSize.STANDARD,
        rerankerBytes = 438_376_864,
        folder = "/home/me/.local/share/notekea/models"
    )
    val noneFits = notInstalled.copy(
        memoryGb = 8,
        leastMemoryGb = 16,
        models = notInstalled.models.map { it.copy(fits = false) },
        recommended = null
    )
    val downloading = notInstalled.copy(
        session = InstallSession(
            ModelSize.STANDARD,
            InstallProgress.Downloading(
                1_940_000_000,
                3_179_314_752,
                24_500_000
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
